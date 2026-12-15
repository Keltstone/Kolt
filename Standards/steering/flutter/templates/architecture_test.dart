// Architecture test template for the Flutter steering set.
// Copy to `test/architecture_test.dart` (single package) or to the workspace
// root `test/` (it scans every package under `packages/` and `app/`).
// Needs only `package:test` (or `flutter_test`). Rules: steering/flutter/tooling.md.
//
// ignore_for_file: avoid_print
import 'dart:io';

import 'package:test/test.dart';

// ── Project knobs ───────────────────────────────────────────────────────────
const _forbiddenInDomain = [
  'package:flutter/', 'dart:ui', 'package:dio/', 'package:drift/',
  'package:sqflite/', 'package:shared_preferences/', 'package:http/',
];
const _softLines = 400, _hardLines = 600;
const _generated = ['.g.dart', '.freezed.dart', '.gr.dart', '.mocks.dart'];
const _diAllowed = ['/app/', '_route.dart']; // where GetIt / di<…> may appear
// ────────────────────────────────────────────────────────────────────────────

class _Src {
  _Src(this.path, this.text) : lines = text.split('\n');
  final String path; // normalized with '/'
  final String text;
  final List<String> lines;
  bool get isDomain => path.contains('/domain/') || path.contains('_domain/');
  bool get isData => path.contains('/data/') || path.contains('_data/');
  bool get isUi =>
      path.contains('/presentation/') || path.contains('_ui/lib');
  Iterable<String> get imports => lines
      .where((l) => l.trimLeft().startsWith(RegExp(r'(import|export) ')))
      .map((l) => l.trim());
}

Directory _root() {
  var d = Directory.current;
  while (!File('${d.path}/pubspec.yaml').existsSync()) {
    if (d.parent.path == d.path) fail('no pubspec.yaml found above cwd');
    d = d.parent;
  }
  return d;
}

String _norm(String p) => p.replaceAll('\\', '/');
bool _gen(String p) => _generated.any(p.endsWith);

List<_Src> _sources(Directory root) => root
    .listSync(recursive: true, followLinks: false)
    .whereType<File>()
    .map((f) => _norm(f.path))
    .where((p) =>
        p.endsWith('.dart') &&
        !_gen(p) &&
        !p.contains('/.dart_tool/') &&
        !p.contains('/build/') &&
        !p.contains('/test/') &&
        !p.contains('/templates/') &&
        (p.contains('/lib/')))
    // path is made root-relative ('/lib/…') so failure output has no local paths
    .map((p) => _Src(p.substring(_norm(root.path).length), File(p).readAsStringSync()))
    .toList();

/// Collects violations as "path: message" lines; test fails if any.
void _expectNone(List<String> v, String rule) =>
    expect(v, isEmpty, reason: '$rule\n${v.join('\n')}');

String? _feature(String path) =>
    RegExp(r'/features/([^/]+)/').firstMatch(path)?.group(1) ??
    RegExp(r'/packages/([a-z0-9]+)_(?:domain|data|ui)/')
        .firstMatch(path)
        ?.group(1);

/// Top-level `dependencies:` keys of a pubspec (no deps of dev_dependencies).
Set<String> _deps(File pubspec) {
  final out = <String>{};
  var inDeps = false;
  for (final l in pubspec.readAsLinesSync()) {
    if (RegExp(r'^\S').hasMatch(l)) inDeps = l.startsWith('dependencies:');
    if (inDeps) {
      final m = RegExp(r'^  ([a-z0-9_]+):').firstMatch(l);
      if (m != null) out.add(m.group(1)!);
    }
  }
  return out;
}

void main() {
  final root = _root();
  final srcs = _sources(root);

  group('layers', () {
    test('domain is pure and inward-only', () {
      final v = <String>[];
      for (final s in srcs.where((s) => s.isDomain)) {
        for (final i in s.imports) {
          if (_forbiddenInDomain.any(i.contains)) v.add('${s.path}: $i');
          if (RegExp(r"/(data|presentation)/|_(data|ui)/").hasMatch(i)) {
            v.add('${s.path}: $i');
          }
        }
      }
      _expectNone(v, 'domain must not import Flutter/IO libs or data/presentation');
    });

    test('presentation ↛ data, data ↛ presentation', () {
      final v = <String>[];
      for (final s in srcs) {
        if (s.isUi && !s.path.contains('/app/')) {
          v.addAll(s.imports
              .where((i) => RegExp(r"/data/|_data/|_data\.dart").hasMatch(i))
              .map((i) => '${s.path}: $i'));
        }
        if (s.isData) {
          v.addAll(s.imports
              .where((i) => RegExp(r"/presentation/|_ui/").hasMatch(i))
              .map((i) => '${s.path}: $i'));
        }
      }
      _expectNone(v, 'presentation must not import data (and vice versa)');
    });

    test('no feature imports another feature\'s data/presentation', () {
      final v = <String>[];
      for (final s in srcs) {
        final own = _feature(s.path);
        if (own == null) continue;
        for (final i in s.imports) {
          final m = RegExp(r'/features/([^/]+)/(data|presentation)/|package:([a-z0-9]+)_(data|ui)/')
              .firstMatch(i);
          final other = m?.group(1) ?? m?.group(3);
          if (other != null && other != own) v.add('${s.path}: $i');
        }
      }
      _expectNone(v, 'cross-feature imports must go through domain/core/router');
    });
  });

  group('same-layer dependencies', () {
    bool hasField(_Src s, String suffix) => RegExp(
            r'(final|late final)\s+(?:\w+\s+)?\w*' + suffix + r'\s+_?\w+;')
        .hasMatch(s.text);

    test('UseCase ↛ UseCase, RepositoryImpl ↛ Repository, DataSource ↛ DataSource', () {
      final v = <String>[];
      for (final s in srcs) {
        if (s.isDomain && s.path.contains('/usecases/') && hasField(s, 'UseCase')) {
          v.add('${s.path}: UseCase depends on UseCase');
        }
        if (s.isData && s.path.endsWith('repository_impl.dart') &&
            hasField(s, 'Repository')) {
          v.add('${s.path}: RepositoryImpl depends on Repository');
        }
        if (s.isData && RegExp(r'class \w+DataSource\b').hasMatch(s.text) &&
            hasField(s, 'DataSource')) {
          v.add('${s.path}: DataSource depends on DataSource');
        }
      }
      _expectNone(v, 'no same-layer dependencies');
    });
  });

  group('conventions', () {
    test('GetIt / di<…> only in app/ and *_route.dart', () {
      final v = srcs
          .where((s) => !_diAllowed.any(s.path.contains))
          .where((s) => RegExp(r'\bGetIt\b|\bdi<').hasMatch(s.text))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'service locator only in the composition root / Route');
    });

    test('one *_contract.dart per screen folder', () {
      final dirs = <String, List<String>>{};
      for (final s in srcs.where((s) => s.path.contains('/presentation/'))) {
        final d = s.path.substring(0, s.path.lastIndexOf('/'));
        (dirs[d] ??= []).add(s.path.split('/').last);
      }
      final v = <String>[];
      dirs.forEach((d, files) {
        final screen = files.any((f) => f.endsWith('_bloc.dart') ||
            f.endsWith('_cubit.dart') || f.endsWith('_screen.dart'));
        final n = files.where((f) => f.endsWith('_contract.dart')).length;
        if (screen && n != 1) v.add('$d: $n contract files (need 1)');
      });
      _expectNone(v, 'exactly one *_contract.dart per screen folder');
    });

    test('no DateTime.now()/Random() in domain or presentation', () {
      final v = srcs
          .where((s) => s.isDomain || s.isUi)
          .where((s) => RegExp(r'DateTime\.now\(\)|\bRandom\(').hasMatch(s.text))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'inject Clock / Random');
    });

    test('Map<String, dynamic> only in data', () {
      final v = srcs
          .where((s) => !s.isData && !s.path.contains('/core/'))
          .where((s) => s.text.contains('Map<String, dynamic>'))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'raw maps belong to DTOs/mappers');
    });

    test('no UnimplementedError/UnsupportedError in data implementations', () {
      final v = srcs
          .where((s) => s.isData)
          .where((s) => RegExp(r'throw\s+(Unimplemented|Unsupported)Error').hasMatch(s.text))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'Liskov: implementations must honour the interface');
    });

    test('no setState-driven navigation / direct Navigator in blocs & screens', () {
      final v = srcs
          .where((s) => s.isUi &&
              (s.path.endsWith('_bloc.dart') || s.path.endsWith('_screen.dart')))
          .where((s) => RegExp(r'Navigator\.(of|push)|context\.(go|push)\(').hasMatch(s.text))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'navigate only from the Route widget');
    });

    test('hardcoded colors / text styles only in design_system', () {
      final v = srcs
          .where((s) => !s.path.contains('design_system'))
          .where((s) => RegExp(r'Color\(0x|TextStyle\(fontSize:').hasMatch(s.text))
          .map((s) => s.path)
          .toList();
      _expectNone(v, 'use theme tokens');
    });

    test('file size caps', () {
      final v = <String>[];
      for (final s in srcs) {
        if (s.lines.length > _hardLines) v.add('${s.path}: ${s.lines.length} lines');
        if (s.lines.length > _softLines) {
          print('WARN ${s.path}: ${s.lines.length} lines (soft cap $_softLines)');
        }
      }
      _expectNone(v, 'hard cap $_hardLines lines');
    });
  });

  group('package graph (workspace)', () {
    final pubspecs = [
      ...Directory('${root.path}/packages').existsSync()
          ? Directory('${root.path}/packages')
              .listSync()
              .whereType<Directory>()
              .map((d) => File('${d.path}/pubspec.yaml'))
              .where((f) => f.existsSync())
          : <File>[],
    ];
    final names = {
      for (final f in pubspecs)
        _norm(f.parent.path).split('/').last: _deps(f),
    };

    test('domain/core packages have no Flutter or IO dependency', () {
      final bad = ['flutter', 'dio', 'drift', 'sqflite', 'shared_preferences'];
      final v = <String>[];
      names.forEach((n, deps) {
        if (n == 'core' || n.endsWith('_domain')) {
          v.addAll(deps.where(bad.contains).map((d) => '$n depends on $d'));
        }
      });
      _expectNone(v, 'pure-Dart packages');
    });

    test('ui ↛ data, no cross-feature data/ui, acyclic', () {
      final v = <String>[];
      names.forEach((n, deps) {
        final f = RegExp(r'^(.+)_(ui|data)$').firstMatch(n);
        if (n.endsWith('_ui')) {
          v.addAll(deps.where((d) => d.endsWith('_data')).map((d) => '$n → $d'));
        }
        if (f != null) {
          v.addAll(deps
              .where((d) => RegExp(r'_(ui|data)$').hasMatch(d) &&
                  !d.startsWith('${f.group(1)}_'))
              .map((d) => '$n → $d (cross-feature)'));
        }
      });
      // cycle check (DFS) among local packages
      final state = <String, int>{};
      bool cyc(String n, List<String> stack) {
        if (state[n] == 1) { v.add('cycle: ${[...stack, n].join(' → ')}'); return true; }
        if (state[n] == 2) return false;
        state[n] = 1;
        for (final d in names[n] ?? <String>{}) {
          if (names.containsKey(d) && cyc(d, [...stack, n])) return true;
        }
        state[n] = 2;
        return false;
      }
      names.keys.forEach((n) => cyc(n, []));
      _expectNone(v, 'package graph rules');
    });
  }, skip: !Directory('${_root().path}/packages').existsSync()
      ? 'single-package project (no packages/)'
      : false);
}
