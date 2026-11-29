import 'flashcard.dart';

class StudySet {
  final int? id;
  final String title;
  final String description;
  final int? folderId;
  final String colorHex;
  final String createdAt;
  final List<Flashcard> cards;

  StudySet({
    this.id,
    required this.title,
    this.description = '',
    this.folderId,
    this.colorHex = '#4255FF',
    required this.createdAt,
    this.cards = const [],
  });

  int get totalCards => cards.length;
  int get masteredCount => cards.where((c) => c.status == 'mastered').length;
  int get learningCount => cards.where((c) => c.status == 'learning').length;
  int get unlearnedCount => cards.where((c) => c.status == 'unlearned').length;
  int get starredCount => cards.where((c) => c.isStarred).length;

  double get progressPercentage =>
      totalCards == 0 ? 0.0 : (masteredCount / totalCards);

  StudySet copyWith({
    int? id,
    String? title,
    String? description,
    int? folderId,
    String? colorHex,
    String? createdAt,
    List<Flashcard>? cards,
  }) {
    return StudySet(
      id: id ?? this.id,
      title: title ?? this.title,
      description: description ?? this.description,
      folderId: folderId ?? this.folderId,
      colorHex: colorHex ?? this.colorHex,
      createdAt: createdAt ?? this.createdAt,
      cards: cards ?? this.cards,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      if (id != null) 'id': id,
      'title': title,
      'description': description,
      'folder_id': folderId,
      'color_hex': colorHex,
      'created_at': createdAt,
    };
  }

  factory StudySet.fromMap(Map<String, dynamic> map, {List<Flashcard> cards = const []}) {
    return StudySet(
      id: map['id'] as int?,
      title: map['title'] as String? ?? 'Chưa đặt tên',
      description: map['description'] as String? ?? '',
      folderId: map['folder_id'] as int?,
      colorHex: map['color_hex'] as String? ?? '#4255FF',
      createdAt: map['created_at'] as String? ?? DateTime.now().toIso8601String(),
      cards: cards,
    );
  }
}
