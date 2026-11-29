class Flashcard {
  final int? id;
  final int setId;
  final String term;
  final String definition;
  final bool isStarred;
  final String status; // 'unlearned', 'learning', 'mastered'
  final int reviewCount;

  Flashcard({
    this.id,
    required this.setId,
    required this.term,
    required this.definition,
    this.isStarred = false,
    this.status = 'unlearned',
    this.reviewCount = 0,
  });

  Flashcard copyWith({
    int? id,
    int? setId,
    String? term,
    String? definition,
    bool? isStarred,
    String? status,
    int? reviewCount,
  }) {
    return Flashcard(
      id: id ?? this.id,
      setId: setId ?? this.setId,
      term: term ?? this.term,
      definition: definition ?? this.definition,
      isStarred: isStarred ?? this.isStarred,
      status: status ?? this.status,
      reviewCount: reviewCount ?? this.reviewCount,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      if (id != null) 'id': id,
      'set_id': setId,
      'term': term,
      'definition': definition,
      'is_starred': isStarred ? 1 : 0,
      'status': status,
      'review_count': reviewCount,
    };
  }

  factory Flashcard.fromMap(Map<String, dynamic> map) {
    return Flashcard(
      id: map['id'] as int?,
      setId: map['set_id'] as int,
      term: map['term'] as String? ?? '',
      definition: map['definition'] as String? ?? '',
      isStarred: (map['is_starred'] as int? ?? 0) == 1,
      status: map['status'] as String? ?? 'unlearned',
      reviewCount: map['review_count'] as int? ?? 0,
    );
  }
}
