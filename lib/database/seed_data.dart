import '../models/flashcard.dart';
import '../models/study_set.dart';

class SeedData {
  static List<StudySet> getInitialSets() {
    final now = DateTime.now().toIso8601String();

    final englishCards = [
      Flashcard(
        setId: 1,
        term: 'Break a leg',
        definition: 'Chúc may mắn (thường dùng trước khi lên sân khấu biểu diễn)',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Bite the bullet',
        definition: 'Cắn răng chịu đựng, đối mặt với tình huống khó khăn không thể tránh',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Hit the nail on the head',
        definition: 'Nói trúng phóc, đoán đúng trọng tâm vấn đề',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Under the weather',
        definition: 'Cảm thấy khó ở, mệt mỏi, ốm nhẹ',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Piece of cake',
        definition: 'Dễ như ăn kẹo, chuyện rất đơn giản',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Once in a blue moon',
        definition: 'Hiếm khi, năm thì mười họa mới xảy ra',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Burn the midnight oil',
        definition: 'Thức khuya làm việc hoặc học bài',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Call it a day',
        definition: 'Kết thúc công việc của một ngày để nghỉ ngơi',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Cost an arm and a leg',
        definition: 'Rất đắt đỏ, tốn kém nhiều tiền',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'See eye to eye',
        definition: 'Đồng tình, có cùng quan điểm với ai đó',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Through thick and thin',
        definition: 'Vượt qua mọi thăng trầm, dù thuận lợi hay khó khăn',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 1,
        term: 'Spill the beans',
        definition: 'Tiết lộ bí mật vô tình hoặc cố ý',
        status: 'unlearned',
      ),
    ];

    final mathPhysicsCards = [
      Flashcard(
        setId: 2,
        term: 'a² + b² = c²',
        definition: 'Định lý Pythagoras: Tổng bình phương hai cạnh góc vuông bằng bình phương cạnh huyền',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'F = m · a',
        definition: 'Định luật II Newton: Lực bằng khối lượng nhân gia tốc',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'E = m · c²',
        definition: 'Hệ thức Einstein: Năng lượng tương đương khối lượng nhân bình phương tốc độ ánh sáng',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'v = s / t',
        definition: 'Công thức vận tốc: Vận tốc bằng quãng đường chia thời gian',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'P = U · I',
        definition: 'Công suất điện: Công suất bằng hiệu điện thế nhân cường độ dòng điện',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'I = U / R',
        definition: 'Định luật Ohm: Cường độ dòng điện tỉ lệ thuận với hiệu điện thế và tỉ lệ nghịch với điện trở',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'S = π · r²',
        definition: 'Diện tích hình tròn: Bằng số Pi nhân bình phương bán kính',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'W = F · s',
        definition: 'Công cơ học: Bằng tích của lực tác dụng và quãng đường dịch chuyển',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'p = F / S',
        definition: 'Áp suất: Bằng áp lực tác dụng vuông góc lên một đơn vị diện tích bị ép',
        status: 'unlearned',
      ),
      Flashcard(
        setId: 2,
        term: 'V = (4/3) · π · r³',
        definition: 'Thể tích hình cầu: Bằng bốn phần ba Pi nhân lập phương bán kính',
        status: 'unlearned',
      ),
    ];

    return [
      StudySet(
        id: 1,
        title: 'Từ vựng Tiếng Anh giao tiếp',
        description: 'Tổng hợp các thành ngữ thông dụng nhất trong giao tiếp hằng ngày.',
        colorHex: '#4255FF',
        createdAt: now,
        cards: englishCards,
      ),
      StudySet(
        id: 2,
        title: 'Công thức Toán/Lý cơ bản',
        description: 'Những định lý, định luật và công thức nền tảng trong Toán & Vật lý.',
        colorHex: '#23C16B',
        createdAt: now,
        cards: mathPhysicsCards,
      ),
    ];
  }
}
