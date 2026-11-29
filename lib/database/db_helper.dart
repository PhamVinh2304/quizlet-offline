import 'dart:convert';
import 'package:sqflite/sqflite.dart';
import 'package:path/path.dart' as p;
import '../models/flashcard.dart';
import '../models/study_set.dart';
import '../models/folder.dart';
import '../models/game_score.dart';
import 'seed_data.dart';

class DBHelper {
  static final DBHelper instance = DBHelper._init();
  static Database? _database;

  DBHelper._init();

  Future<Database> get database async {
    if (_database != null) return _database!;
    _database = await _initDB('quizlet_offline.db');
    return _database!;
  }

  Future<Database> _initDB(String filePath) async {
    final dbPath = await getDatabasesPath();
    final path = p.join(dbPath, filePath);

    return await openDatabase(
      path,
      version: 1,
      onCreate: _createDB,
    );
  }

  Future<void> _createDB(Database db, int version) async {
    await db.execute('''
      CREATE TABLE folders (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        name TEXT NOT NULL,
        description TEXT,
        created_at TEXT NOT NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE sets (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        title TEXT NOT NULL,
        description TEXT,
        folder_id INTEGER,
        color_hex TEXT,
        created_at TEXT NOT NULL,
        FOREIGN KEY (folder_id) REFERENCES folders(id) ON DELETE SET NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE cards (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        set_id INTEGER NOT NULL,
        term TEXT NOT NULL,
        definition TEXT NOT NULL,
        is_starred INTEGER NOT NULL DEFAULT 0,
        status TEXT NOT NULL DEFAULT 'unlearned',
        review_count INTEGER NOT NULL DEFAULT 0,
        FOREIGN KEY (set_id) REFERENCES sets(id) ON DELETE CASCADE
      )
    ''');

    await db.execute('''
      CREATE TABLE high_scores (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        set_id INTEGER NOT NULL,
        game_type TEXT NOT NULL,
        score INTEGER NOT NULL,
        time_spent_seconds REAL NOT NULL,
        created_at TEXT NOT NULL
      )
    ''');

    await db.execute('''
      CREATE TABLE user_profile (
        id INTEGER PRIMARY KEY,
        gems INTEGER NOT NULL DEFAULT 100,
        streak INTEGER NOT NULL DEFAULT 1,
        last_active_date TEXT NOT NULL
      )
    ''');

    final today = DateTime.now().toIso8601String().substring(0, 10);
    await db.insert('user_profile', {
      'id': 1,
      'gems': 150,
      'streak': 3,
      'last_active_date': today,
    });

    // Seed Initial Sets
    await _seedInitialData(db);
  }

  Future<void> _seedInitialData(Database db) async {
    final sets = SeedData.getInitialSets();
    for (final s in sets) {
      final setId = await db.insert('sets', s.toMap());
      for (final card in s.cards) {
        await db.insert('cards', card.copyWith(setId: setId).toMap());
      }
    }
  }

  // --- Study Sets & Cards ---

  Future<List<StudySet>> getAllSets({String? searchQuery, int? folderId}) async {
    final db = await database;
    String whereClause = '';
    List<dynamic> whereArgs = [];

    if (searchQuery != null && searchQuery.trim().isNotEmpty) {
      whereClause += '(title LIKE ? OR description LIKE ?)';
      whereArgs.add('%$searchQuery%');
      whereArgs.add('%$searchQuery%');
    }

    if (folderId != null) {
      if (whereClause.isNotEmpty) whereClause += ' AND ';
      whereClause += 'folder_id = ?';
      whereArgs.add(folderId);
    }

    final List<Map<String, dynamic>> setMaps = await db.query(
      'sets',
      where: whereClause.isEmpty ? null : whereClause,
      whereArgs: whereArgs.isEmpty ? null : whereArgs,
      orderBy: 'id DESC',
    );

    List<StudySet> result = [];
    for (final sMap in setMaps) {
      final int setId = sMap['id'];
      final List<Map<String, dynamic>> cardMaps = await db.query(
        'cards',
        where: 'set_id = ?',
        whereArgs: [setId],
      );
      final cards = cardMaps.map((c) => Flashcard.fromMap(c)).toList();
      result.add(StudySet.fromMap(sMap, cards: cards));
    }
    return result;
  }

  Future<StudySet?> getSetById(int id) async {
    final db = await database;
    final List<Map<String, dynamic>> setMaps = await db.query(
      'sets',
      where: 'id = ?',
      whereArgs: [id],
    );
    if (setMaps.isEmpty) return null;

    final List<Map<String, dynamic>> cardMaps = await db.query(
      'cards',
      where: 'set_id = ?',
      whereArgs: [id],
    );
    final cards = cardMaps.map((c) => Flashcard.fromMap(c)).toList();
    return StudySet.fromMap(setMaps.first, cards: cards);
  }

  Future<int> insertSet(StudySet set, List<Flashcard> cards) async {
    final db = await database;
    return await db.transaction((txn) async {
      final setId = await txn.insert('sets', set.toMap());
      for (final card in cards) {
        await txn.insert('cards', card.copyWith(setId: setId).toMap());
      }
      return setId;
    });
  }

  Future<int> updateSet(StudySet set) async {
    final db = await database;
    return await db.update(
      'sets',
      set.toMap(),
      where: 'id = ?',
      whereArgs: [set.id],
    );
  }

  Future<void> deleteSet(int setId) async {
    final db = await database;
    await db.transaction((txn) async {
      await txn.delete('cards', where: 'set_id = ?', whereArgs: [setId]);
      await txn.delete('high_scores', where: 'set_id = ?', whereArgs: [setId]);
      await txn.delete('sets', where: 'id = ?', whereArgs: [setId]);
    });
  }

  Future<int> insertCard(Flashcard card) async {
    final db = await database;
    return await db.insert('cards', card.toMap());
  }

  Future<int> updateCard(Flashcard card) async {
    final db = await database;
    return await db.update(
      'cards',
      card.toMap(),
      where: 'id = ?',
      whereArgs: [card.id],
    );
  }

  Future<int> deleteCard(int id) async {
    final db = await database;
    return await db.delete('cards', where: 'id = ?', whereArgs: [id]);
  }

  Future<void> toggleCardStar(int cardId, bool isStarred) async {
    final db = await database;
    await db.update(
      'cards',
      {'is_starred': isStarred ? 1 : 0},
      where: 'id = ?',
      whereArgs: [cardId],
    );
  }

  Future<void> updateCardStatus(int cardId, String status) async {
    final db = await database;
    await db.rawUpdate('''
      UPDATE cards 
      SET status = ?, review_count = review_count + 1 
      WHERE id = ?
    ''', [status, cardId]);
  }

  Future<void> resetSetProgress(int setId) async {
    final db = await database;
    await db.update(
      'cards',
      {'status': 'unlearned'},
      where: 'set_id = ?',
      whereArgs: [setId],
    );
  }

  // --- Folders ---

  Future<List<Folder>> getAllFolders() async {
    final db = await database;
    final List<Map<String, dynamic>> folderMaps = await db.query(
      'folders',
      orderBy: 'id DESC',
    );

    List<Folder> folders = [];
    for (final f in folderMaps) {
      final int folderId = f['id'];
      final countResult = await db.rawQuery(
        'SELECT COUNT(*) as count FROM sets WHERE folder_id = ?',
        [folderId],
      );
      final count = Sqflite.firstIntValue(countResult) ?? 0;
      folders.add(Folder.fromMap(f, setCount: count));
    }
    return folders;
  }

  Future<int> insertFolder(Folder folder) async {
    final db = await database;
    return await db.insert('folders', folder.toMap());
  }

  Future<int> deleteFolder(int folderId) async {
    final db = await database;
    await db.update(
      'sets',
      {'folder_id': null},
      where: 'folder_id = ?',
      whereArgs: [folderId],
    );
    return await db.delete('folders', where: 'id = ?', whereArgs: [folderId]);
  }

  // --- User Profile (Gems & Streak) ---

  Future<Map<String, dynamic>> getUserProfile() async {
    final db = await database;
    final list = await db.query('user_profile', where: 'id = 1');
    if (list.isNotEmpty) {
      return list.first;
    }
    return {'gems': 100, 'streak': 1};
  }

  Future<void> addGems(int amount) async {
    final db = await database;
    await db.rawUpdate('''
      UPDATE user_profile 
      SET gems = gems + ? 
      WHERE id = 1
    ''', [amount]);
  }

  Future<void> updateStreakOnStudy() async {
    final db = await database;
    final list = await db.query('user_profile', where: 'id = 1');
    if (list.isEmpty) return;

    final profile = list.first;
    final lastActiveStr = profile['last_active_date'] as String;
    final currentStreak = profile['streak'] as int;

    final todayStr = DateTime.now().toIso8601String().substring(0, 10);
    if (lastActiveStr == todayStr) {
      // Already studied today
      return;
    }

    final lastDate = DateTime.tryParse(lastActiveStr) ?? DateTime.now();
    final diffDays = DateTime.now().difference(lastDate).inDays;

    int newStreak = currentStreak;
    if (diffDays == 1) {
      newStreak += 1;
    } else if (diffDays > 1) {
      newStreak = 1;
    }

    await db.update(
      'user_profile',
      {
        'streak': newStreak,
        'last_active_date': todayStr,
      },
      where: 'id = 1',
    );
  }

  // --- High Scores ---

  Future<void> recordHighScore(GameScore score) async {
    final db = await database;
    await db.insert('high_scores', score.toMap());
  }

  Future<List<GameScore>> getHighScores(int setId, String gameType) async {
    final db = await database;
    final list = await db.query(
      'high_scores',
      where: 'set_id = ? AND game_type = ?',
      whereArgs: [setId, gameType],
      orderBy: gameType == 'match' ? 'time_spent_seconds ASC' : 'score DESC',
      limit: 5,
    );
    return list.map((e) => GameScore.fromMap(e)).toList();
  }

  // --- Backup & Restore (JSON) ---

  Future<String> exportBackupJson() async {
    final sets = await getAllSets();
    final folders = await getAllFolders();
    final profile = await getUserProfile();

    final exportData = {
      'version': 1,
      'exported_at': DateTime.now().toIso8601String(),
      'profile': profile,
      'folders': folders.map((f) => f.toMap()).toList(),
      'sets': sets.map((s) => {
        ...s.toMap(),
        'cards': s.cards.map((c) => c.toMap()).toList(),
      }).toList(),
    };

    return jsonEncode(exportData);
  }

  Future<bool> importBackupJson(String jsonString) async {
    try {
      final data = jsonDecode(jsonString) as Map<String, dynamic>;
      final db = await database;

      await db.transaction((txn) async {
        // Clear existing data
        await txn.delete('cards');
        await txn.delete('sets');
        await txn.delete('folders');
        await txn.delete('high_scores');

        // Restore folders
        if (data.containsKey('folders')) {
          final foldersList = data['folders'] as List<dynamic>;
          for (final f in foldersList) {
            await txn.insert('folders', Map<String, dynamic>.from(f));
          }
        }

        // Restore sets & cards
        if (data.containsKey('sets')) {
          final setsList = data['sets'] as List<dynamic>;
          for (final s in setsList) {
            final sMap = Map<String, dynamic>.from(s);
            final cardsList = sMap['cards'] as List<dynamic>? ?? [];
            sMap.remove('cards');
            final setId = await txn.insert('sets', sMap);
            for (final c in cardsList) {
              final cMap = Map<String, dynamic>.from(c);
              cMap['set_id'] = setId;
              cMap.remove('id');
              await txn.insert('cards', cMap);
            }
          }
        }

        // Restore profile
        if (data.containsKey('profile')) {
          final pMap = Map<String, dynamic>.from(data['profile']);
          await txn.update('user_profile', {
            'gems': pMap['gems'] ?? 100,
            'streak': pMap['streak'] ?? 1,
          }, where: 'id = 1');
        }
      });
      return true;
    } catch (e) {
      return false;
    }
  }
}
