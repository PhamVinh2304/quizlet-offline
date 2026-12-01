package com.hsa.quizletoffline.data.local

import com.hsa.quizletoffline.data.local.entity.FlashcardEntity
import com.hsa.quizletoffline.data.local.entity.StudySetEntity

object SeedData {

    data class SeedDeck(
        val studySet: StudySetEntity,
        val cards: List<FlashcardEntity>
    )

    fun getInitialDecks(): List<SeedDeck> {
        val now = System.currentTimeMillis()

        val phrasalVerbsSet = StudySetEntity(
            title = "Advanced Phrasal Verbs",
            description = "Cụm động từ nâng cao C1-C2 thường gặp trong bài thi đọc hiểu & giao tiếp học thuật.",
            colorHex = "#4255FF",
            createdAt = now,
            updatedAt = now
        )

        val phrasalVerbsCards = listOf(
            FlashcardEntity(
                setId = 0,
                term = "bring about",
                definition = "gây ra, mang lại (sự thay đổi)",
                englishDefinition = "to cause something to happen",
                ipa = "/brɪŋ əˈbaʊt/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "The new curriculum will bring about major improvements in student engagement.",
                mnemonic = "Bring (mang) + about (xung quanh) -> làm nảy sinh sự thay đổi.",
                wordFamily = "bring (v), bringing (n)",
                rootOrigin = "Old English bringan (to bear/produce)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "come across",
                definition = "tình cờ bắt gặp, tình cờ tìm thấy",
                englishDefinition = "to find or meet someone or something by chance",
                ipa = "/kʌm əˈkrɒs/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "I came across an old diary while cleaning the attic yesterday.",
                mnemonic = "Đi ngang qua (across) bỗng chạm mặt -> tình cờ gặp.",
                wordFamily = "come (v), outcome (n), incoming (adj)",
                rootOrigin = "Old English cuman + a-cross"
            ),
            FlashcardEntity(
                setId = 0,
                term = "put off",
                definition = "trì hoãn, hoãn lại",
                englishDefinition = "to postpone or delay something until a later time",
                ipa = "/pʊt ɒf/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Never put off until tomorrow what you can master today.",
                mnemonic = "Đặt (put) sang một bên (off) -> trì hoãn.",
                wordFamily = "put (v), output (n), input (n)",
                rootOrigin = "Old English putian (to push/place)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "put up with",
                definition = "chịu đựng (ai/điều khó chịu)",
                englishDefinition = "to tolerate or accept an unpleasant situation or person",
                ipa = "/pʊt ʌp wɪð/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "It is difficult to put up with constant construction noise outside.",
                mnemonic = "Giữ mình đứng vững (put up) cùng với (with) thứ khó chịu.",
                wordFamily = "tolerate (v), tolerant (adj), tolerance (n)",
                rootOrigin = "Idiomatic phrasal triad"
            ),
            FlashcardEntity(
                setId = 0,
                term = "carry out",
                definition = "tiến hành, thực hiện (thí nghiệm/kế hoạch)",
                englishDefinition = "to conduct, perform, or complete a task or experiment",
                ipa = "/ˈkæri aʊt/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Scientists will carry out a comprehensive study on solar energy.",
                mnemonic = "Mang (carry) ý tưởng ra ngoài (out) thực tế -> thực hiện.",
                wordFamily = "carry (v), carrier (n), carriage (n)",
                rootOrigin = "Old Norman carier (to transport)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "account for",
                definition = "chiếm tỉ lệ; giải thích cho nguyên nhân",
                englishDefinition = "to form a particular amount or explain the reason for something",
                ipa = "/əˈkaʊnt fɔːr/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Renewable sources now account for nearly forty percent of total power.",
                mnemonic = "Account (bản kê/tài khoản) giải trình cho (for) con số.",
                wordFamily = "account (n/v), accountable (adj), accountability (n)",
                rootOrigin = "Latin ad- (to) + computare (to calculate)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "cut down on",
                definition = "cắt giảm (lượng tiêu thụ)",
                englishDefinition = "to reduce the amount or number of something consumed",
                ipa = "/kʌt daʊn ɒn/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Doctors advised him to cut down on refined sugar and caffeine.",
                mnemonic = "Cắt (cut) thấp xuống (down) -> cắt giảm.",
                wordFamily = "cut (v/n), shortcut (n)",
                rootOrigin = "Middle English cutten"
            ),
            FlashcardEntity(
                setId = 0,
                term = "look up to",
                definition = "kính trọng, ngưỡng mộ",
                englishDefinition = "to admire and respect someone deeply",
                ipa = "/lʊk ʌp tuː/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Many young engineers look up to mentors who share knowledge generously.",
                mnemonic = "Ngước nhìn lên (look up) -> ngưỡng mộ.",
                wordFamily = "look (v/n), outlook (n)",
                rootOrigin = "Old English locian (to gaze)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "look down on",
                definition = "coi thường, khinh thường",
                englishDefinition = "to think that you are better than someone else",
                ipa = "/lʊk daʊn ɒn/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "We should never look down on people based on their background.",
                mnemonic = "Nhìn xuống (look down) -> xem thường (đối nghĩa look up to).",
                wordFamily = "look (v/n), overlook (v)",
                rootOrigin = "Old English locian + down"
            ),
            FlashcardEntity(
                setId = 0,
                term = "turn down",
                definition = "từ chối (lời mời/đề nghị); vặn nhỏ",
                englishDefinition = "to reject an offer, request, or invitation",
                ipa = "/tɜːn daʊn/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "She decided to turn down the scholarship to stay close to her family.",
                mnemonic = "Quay úp xuống (turn down) tờ đề nghị -> từ chối.",
                wordFamily = "turn (v/n), turnout (n), downturn (n)",
                rootOrigin = "Latin tornare (to turn on a lathe)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "make up for",
                definition = "bù đắp cho",
                englishDefinition = "to compensate for something bad or missing",
                ipa = "/meɪk ʌp fɔːr/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "His extraordinary determination helps make up for his lack of experience.",
                mnemonic = "Làm đầy lại (make up) cho phần thiếu hụt.",
                wordFamily = "make (v), maker (n), makeshift (adj)",
                rootOrigin = "Old English macian"
            ),
            FlashcardEntity(
                setId = 0,
                term = "phase out",
                definition = "loại bỏ dần theo từng giai đoạn",
                englishDefinition = "to gradually stop using or providing something",
                ipa = "/feɪz aʊt/",
                partOfSpeech = "phrasal verb",
                exampleSentence = "Several cities plan to phase out single-use plastic bags by next year.",
                mnemonic = "Qua từng giai đoạn (phase) rồi bỏ ra ngoài (out).",
                wordFamily = "phase (n/v), phasing (n)",
                rootOrigin = "Greek phasis (appearance/stage)"
            )
        )

        val academicHsaSet = StudySetEntity(
            title = "Academic & HSA Vocabulary",
            description = "Từ vựng học thuật trọng tâm luyện thi ĐGNL (HSA) & IELTS, kèm Word Family, gốc từ và các cặp từ dễ nhầm lẫn.",
            colorHex = "#9B51E0",
            createdAt = now - 1000L,
            updatedAt = now - 1000L
        )

        val academicHsaCards = listOf(
            FlashcardEntity(
                setId = 0,
                term = "unpredictable",
                definition = "không thể đoán trước được",
                englishDefinition = "likely to change suddenly and without reason; impossible to foresee",
                ipa = "/ˌʌnprɪˈdɪktəbl/",
                partOfSpeech = "adj",
                exampleSentence = "The coastal weather during monsoon season is completely unpredictable.",
                mnemonic = "un- (không) + pre- (trước) + dict (nói) + -able -> không nói trước được.",
                wordFamily = "predict (v), prediction (n), predictable (adj), unpredictable (adj)",
                rootOrigin = "un- (not) + pre- (before) + dict (say)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "adapt",
                definition = "thích nghi, điều chỉnh cho phù hợp",
                englishDefinition = "to change behavior or structure to fit new conditions",
                ipa = "/əˈdæpt/",
                partOfSpeech = "verb",
                exampleSentence = "Desert plants must adapt quickly to extreme temperature shifts.",
                mnemonic = "adApt có chữ A = Adjust (điều chỉnh để thích nghi).",
                wordFamily = "adapt (v), adaptation (n), adaptable (adj), adaptive (adj)",
                rootOrigin = "ad- (to) + aptare (to fit)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "adopt",
                definition = "áp dụng (phương pháp); nhận nuôi",
                englishDefinition = "to formally accept or start using a new method, policy, or child",
                ipa = "/əˈdɒpt/",
                partOfSpeech = "verb",
                exampleSentence = "Many universities decided to adopt digital assessment platforms.",
                mnemonic = "adOpt có chữ O = Option (chọn lấy để áp dụng/nhận nuôi).",
                wordFamily = "adopt (v), adoption (n), adoptive (adj), adopted (adj)",
                rootOrigin = "ad- (to) + optare (to choose)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "affect",
                definition = "tác động đến, ảnh hưởng đến (động từ)",
                englishDefinition = "to produce a change in or influence someone or something",
                ipa = "/əˈfekt/",
                partOfSpeech = "verb",
                exampleSentence = "Lack of deep sleep can severely affect long-term memory retention.",
                mnemonic = "Affect bắt đầu bằng A = Action (động từ tác động).",
                wordFamily = "affect (v), affection (n), affective (adj)",
                rootOrigin = "ad- (to) + facere (to do/make)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "effect",
                definition = "kết quả, tác động, hiệu ứng (danh từ)",
                englishDefinition = "a result or consequence produced by a cause",
                ipa = "/ɪˈfekt/",
                partOfSpeech = "noun",
                exampleSentence = "The greenhouse effect plays a critical role in global climate trends.",
                mnemonic = "Effect bắt đầu bằng E = End result (kết quả).",
                wordFamily = "effect (n), effective (adj), effectively (adv), effectiveness (n)",
                rootOrigin = "ex- (out) + facere (to make)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "complement",
                definition = "bổ sung hoàn thiện cho nhau",
                englishDefinition = "to add to something in a way that enhances or completes it",
                ipa = "/ˈkɒmplɪment/",
                partOfSpeech = "verb",
                exampleSentence = "Spaced repetition and active recall complement each other perfectly.",
                mnemonic = "complEment có chữ E giống complEte (hoàn thiện).",
                wordFamily = "complement (v/n), complementary (adj)",
                rootOrigin = "com- (together) + plere (to fill)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "compliment",
                definition = "lời khen ngợi; khen ngợi",
                englishDefinition = "a polite expression of praise or admiration",
                ipa = "/ˈkɒmplɪmənt/",
                partOfSpeech = "noun",
                exampleSentence = "She received a warm compliment on her eloquent presentation.",
                mnemonic = "complIment có chữ I = I like you (lời khen).",
                wordFamily = "compliment (n/v), complimentary (adj)",
                rootOrigin = "Latin complere (courteous fulfillment)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "elicit",
                definition = "gợi ra, thu được (phản hồi/thông tin)",
                englishDefinition = "to draw out a response, answer, or reaction from someone",
                ipa = "/iˈlɪsɪt/",
                partOfSpeech = "verb",
                exampleSentence = "The teacher's open-ended question managed to elicit thoughtful answers.",
                mnemonic = "E-licit (e = ex = out) -> kéo thông tin ra ngoài.",
                wordFamily = "elicit (v), elicitation (n)",
                rootOrigin = "e- (out) + lacere (to draw/entice)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "illicit",
                definition = "bất hợp pháp, trái phép",
                englishDefinition = "forbidden by law, rules, or social custom",
                ipa = "/ɪˈlɪsɪt/",
                partOfSpeech = "adj",
                exampleSentence = "Authorities launched an investigation into illicit trade networks.",
                mnemonic = "ILL-icit bắt đầu bằng ILL giống ILLegal (bất hợp pháp).",
                wordFamily = "illicit (adj), illicitly (adv), illicitness (n)",
                rootOrigin = "in- (not) + licitus (permitted)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "sustainable",
                definition = "bền vững, có thể duy trì lâu dài",
                englishDefinition = "able to be maintained at a certain rate without depleting resources",
                ipa = "/səˈsteɪnəbl/",
                partOfSpeech = "adj",
                exampleSentence = "Transitioning to sustainable agriculture protects soil biodiversity.",
                mnemonic = "sus- (dưới) + tain (giữ) -> nâng đỡ giữ vững lâu dài.",
                wordFamily = "sustain (v), sustainable (adj), sustainability (n), unsustainable (adj)",
                rootOrigin = "sub- (from below) + tenere (to hold)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "ubiquitous",
                definition = "có mặt ở khắp mọi nơi, phổ biến rộng khắp",
                englishDefinition = "present, appearing, or found everywhere at once",
                ipa = "/juːˈbɪkwɪtəs/",
                partOfSpeech = "adj",
                exampleSentence = "Smartphones have become ubiquitous tools in modern daily life.",
                mnemonic = "Latin ubique = everywhere (ở đâu cũng thấy).",
                wordFamily = "ubiquity (n), ubiquitous (adj), ubiquitously (adv)",
                rootOrigin = "Latin ubique (everywhere)"
            ),
            FlashcardEntity(
                setId = 0,
                term = "ephemeral",
                definition = "ngắn ngủi, phù du, chóng tàn",
                englishDefinition = "lasting for only a very short period of time",
                ipa = "/ɪˈfemərəl/",
                partOfSpeech = "adj",
                exampleSentence = "Cherry blossoms are admired precisely because their beauty is ephemeral.",
                mnemonic = "epi- (trên) + hemera (1 ngày) -> chỉ tồn tại một ngày ngắn ngủi.",
                wordFamily = "ephemeral (adj), ephemerally (adv), ephemerality (n)",
                rootOrigin = "Greek epi- (on) + hemera (day)"
            )
        )

        return listOf(
            SeedDeck(phrasalVerbsSet, phrasalVerbsCards),
            SeedDeck(academicHsaSet, academicHsaCards)
        )
    }
}
