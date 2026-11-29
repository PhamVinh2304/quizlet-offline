enum AnswerWithMode {
  term,       // Display Definition as Question, answer with Term
  definition, // Display Term as Question, answer with Definition
  both,       // Randomly mix both
}

class StudyOptions {
  // 1. General
  final bool shuffle;
  final bool autoTts;
  final bool starredOnly;

  // 2. Answer with
  final AnswerWithMode answerWith;

  // 3. Question types
  final bool enableFlashcards;
  final bool enableMultipleChoice;
  final bool enableWritten;

  const StudyOptions({
    this.shuffle = false,
    this.autoTts = true,
    this.starredOnly = false,
    this.answerWith = AnswerWithMode.definition,
    this.enableFlashcards = true,
    this.enableMultipleChoice = true,
    this.enableWritten = true,
  });

  StudyOptions copyWith({
    bool? shuffle,
    bool? autoTts,
    bool? starredOnly,
    AnswerWithMode? answerWith,
    bool? enableFlashcards,
    bool? enableMultipleChoice,
    bool? enableWritten,
  }) {
    // Ensure at least one question type is active
    bool fc = enableFlashcards ?? this.enableFlashcards;
    bool mc = enableMultipleChoice ?? this.enableMultipleChoice;
    bool wr = enableWritten ?? this.enableWritten;

    if (!fc && !mc && !wr) {
      // Default to keeping at least one on
      fc = true;
    }

    return StudyOptions(
      shuffle: shuffle ?? this.shuffle,
      autoTts: autoTts ?? this.autoTts,
      starredOnly: starredOnly ?? this.starredOnly,
      answerWith: answerWith ?? this.answerWith,
      enableFlashcards: fc,
      enableMultipleChoice: mc,
      enableWritten: wr,
    );
  }

  Map<String, dynamic> toMap() {
    return {
      'shuffle': shuffle,
      'autoTts': autoTts,
      'starredOnly': starredOnly,
      'answerWith': answerWith.name,
      'enableFlashcards': enableFlashcards,
      'enableMultipleChoice': enableMultipleChoice,
      'enableWritten': enableWritten,
    };
  }

  factory StudyOptions.fromMap(Map<String, dynamic> map) {
    return StudyOptions(
      shuffle: map['shuffle'] as bool? ?? false,
      autoTts: map['autoTts'] as bool? ?? true,
      starredOnly: map['starredOnly'] as bool? ?? false,
      answerWith: AnswerWithMode.values.firstWhere(
        (e) => e.name == map['answerWith'],
        orElse: () => AnswerWithMode.definition,
      ),
      enableFlashcards: map['enableFlashcards'] as bool? ?? true,
      enableMultipleChoice: map['enableMultipleChoice'] as bool? ?? true,
      enableWritten: map['enableWritten'] as bool? ?? true,
    );
  }
}
