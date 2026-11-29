class GameScore {
  final int? id;
  final int setId;
  final String gameType; // 'match', 'blast', 'blocks', 'test'
  final int score;
  final double timeSpentSeconds;
  final String createdAt;

  GameScore({
    this.id,
    required this.setId,
    required this.gameType,
    required this.score,
    required this.timeSpentSeconds,
    required this.createdAt,
  });

  Map<String, dynamic> toMap() {
    return {
      if (id != null) 'id': id,
      'set_id': setId,
      'game_type': gameType,
      'score': score,
      'time_spent_seconds': timeSpentSeconds,
      'created_at': createdAt,
    };
  }

  factory GameScore.fromMap(Map<String, dynamic> map) {
    return GameScore(
      id: map['id'] as int?,
      setId: map['set_id'] as int,
      gameType: map['game_type'] as String? ?? 'test',
      score: map['score'] as int? ?? 0,
      timeSpentSeconds: (map['time_spent_seconds'] as num?)?.toDouble() ?? 0.0,
      createdAt: map['created_at'] as String? ?? DateTime.now().toIso8601String(),
    );
  }
}
