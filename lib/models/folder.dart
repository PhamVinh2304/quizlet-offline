class Folder {
  final int? id;
  final String name;
  final String description;
  final String createdAt;
  final int setCount;

  Folder({
    this.id,
    required this.name,
    this.description = '',
    required this.createdAt,
    this.setCount = 0,
  });

  Folder copyWith({
    int? id,
    String? name,
    String? description,
    String? createdAt,
    int? setCount,
  }) {
    return Folder(
      id: id ?? this.id,
      name: name ?? this.name,
      description: description ?? this.description,
      createdAt: createdAt ?? this.createdAt,
      setCount: setCount ?? this.setCount,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      if (id != null) 'id': id,
      'name': name,
      'description': description,
      'created_at': createdAt,
    };
  }

  factory Folder.fromMap(Map<String, dynamic> map, {int setCount = 0}) {
    return Folder(
      id: map['id'] as int?,
      name: map['name'] as String? ?? 'Thư mục mới',
      description: map['description'] as String? ?? '',
      createdAt: map['created_at'] as String? ?? DateTime.now().toIso8601String(),
      setCount: setCount,
    );
  }
}
