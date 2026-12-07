package com.example.utils

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ThoughtOfTheDay(
    val hindi: String,
    val english: String,
    val author: String,
)

data class WordOfTheDay(
    val word: String,
    val pronunciation: String,
    val englishMeaning: String,
    val hindiMeaning: String,
    val example: String,
)

data class DailySpotlight(
    val thought: ThoughtOfTheDay,
    val word: WordOfTheDay,
    val formattedDate: String,
    val dayIndex: Int,
)

object DailySpotlightBank {
    val SUVICHAR_BANK = listOf(
        ThoughtOfTheDay("विद्या ददाति विनयम्।", "Knowledge bestows humility; from humility comes true worthiness.", "Sanskrit Subhashita"),
        ThoughtOfTheDay("सा विद्या या विमुक्तये।", "True knowledge is that which liberates the mind from ignorance.", "Vishnu Purana"),
        ThoughtOfTheDay("उद्यमेन हि सिध्यन्ति कार्याणि न मनोरथैः।", "Tasks are accomplished through dedicated effort, not mere wishes.", "Panchatantra"),
        ThoughtOfTheDay("योगः कर्मसु कौशलम्।", "Excellence and mindfulness in action is true Yoga.", "Bhagavad Gita 2.50"),
        ThoughtOfTheDay("उठो, जागो और तब तक मत रुको जब तक लक्ष्य प्राप्त न हो।", "Arise, awake, and stop not until the goal is reached.", "Swami Vivekananda"),
        ThoughtOfTheDay("शिक्षा सबसे शक्तिशाली हथियार है जिससे आप दुनिया बदल सकते हैं।", "Education is the most powerful weapon with which you can change the world.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("सपने वे नहीं जो आप सोते समय देखते हैं, सपने वे हैं जो आपको सोने नहीं देते।", "Dreams are not what you see in sleep; dreams are those that keep you awake.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("अनुशासन और आत्मविश्वास सफलता के दो पंख हैं।", "Discipline and self-confidence are the two wings of success.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("जो आज ईमानदारी से सीखोगे, वही कल का उज्ज्वल भविष्य बनेगा।", "What you learn honestly today becomes the bright future you build tomorrow.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("समय का सम्मान करने वाला विद्यार्थी कभी असफल नहीं होता।", "A student who respects time never tastes lasting failure.", "Acharya Chanakya"),
        ThoughtOfTheDay("अभ्यास से ही कठिन से कठिन विषय भी सरल बन जाता है।", "Consistent practice turns even the toughest subject into an easy habit.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("चरित्र निर्माण ही सच्ची शिक्षा का सर्वोच्च उद्देश्य है।", "Character building is the highest purpose of true education.", "Swami Vivekananda"),
        ThoughtOfTheDay("एक अच्छी पुस्तक सौ सच्चे मित्रों के बराबर होती है।", "One good book is equal to a hundred true friends.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("जहाँ प्रयत्न की ऊँचाई होती है, वहाँ भाग्य को भी झुकना पड़ता है।", "Where effort rises high, even destiny bows down.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("निरंतर स्वाध्याय बुद्धि को प्रखर और मन को शांत बनाता है।", "Daily self-study sharpens the intellect and calms the mind.", "Acharya Vinoba Bhave"),
        ThoughtOfTheDay("अपने गुरुजनों का सम्मान करना सफलता की पहली सीढ़ी है।", "Respecting your teachers is the first step on the ladder of success.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("मन के जीते जीत है, मन के हारे हार।", "Victory begins in a determined mind; defeat begins when the mind gives up.", "Sant Kabir"),
        ThoughtOfTheDay("धैर्य, संयम और परिश्रम त्रिवेणी संगम की तरह जीवन को पवित्र बनाते हैं।", "Patience, self-control, and hard work purify life like a sacred confluence.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("संस्कृति और विज्ञान का संतुलन ही आधुनिक भारत की शक्ति है।", "The harmony of timeless culture and modern science is India’s true strength.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("प्रश्न पूछने की जिज्ञासा ही विज्ञान और ज्ञान की जननी है।", "Curiosity to ask thoughtful questions is the mother of science and discovery.", "Dr. C.V. Raman"),
        ThoughtOfTheDay("माता-पिता की सेवा और उनका आशीर्वाद जीवन की सबसे बड़ी पूँजी है।", "Serving and earning the blessings of parents is life’s greatest treasure.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("हर नया दिन एक कोरा पन्ना है जिस पर आप सुंदर इतिहास लिख सकते हैं।", "Every new day is a fresh blank page on which you can write something worthy.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("सकारात्मक सोच कठिन से कठिन परीक्षा को भी अवसर में बदल देती है।", "Positive thinking turns even the hardest exam into an opportunity to shine.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("विद्यार्थी जीवन तपस्या है; आज की तपस्या कल का गौरव है।", "Student life is sacred discipline; today’s effort becomes tomorrow’s pride.", "Pt. Madan Mohan Malaviya"),
        ThoughtOfTheDay("केवल अंक प्राप्त करना ही नहीं, विषय को समझना असली शिक्षा है।", "True education is understanding concepts deeply, not merely chasing marks.", "Rabindranath Tagore"),
        ThoughtOfTheDay("एक दीपक से हजारों दीपक जलाए जा सकते हैं बिना उसका प्रकाश कम हुए।", "Thousands of candles can be lit from a single lamp without diminishing its flame.", "Gautama Buddha"),
        ThoughtOfTheDay("लिखकर अभ्यास करने से स्मरण शक्ति कई गुना बढ़ जाती है।", "Practising by writing strengthens memory and clarity many times over.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("पेड़ फलों से लदने पर झुक जाता है; ज्ञानी व्यक्ति भी विनम्र होता है।", "A tree laden with fruit bends gently; likewise, wise people stay humble.", "Sant Kabir"),
        ThoughtOfTheDay("जल की एक-एक बूँद से घड़ा भरता है; प्रतिदिन के अभ्यास से विद्वता आती है।", "Drop by drop fills the pitcher; day-by-day study builds mastery.", "Hitopadesha"),
        ThoughtOfTheDay("सपनों को हकीकत बनाने के लिए कल्पना के साथ योजना भी जरूरी है।", "Turning dreams into reality requires both bold imagination and steady planning.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("ज्ञान बाँटने से घटता नहीं, बल्कि और अधिक चमकता है।", "Sharing knowledge never reduces it; it makes your own clarity shine brighter.", "Sanskrit Subhashita"),
        ThoughtOfTheDay("नियमित दोहराव ही परीक्षा में आत्मविश्वास का असली आधार है।", "Regular revision is the real foundation of calm confidence in any exam.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("जीवन में ऊँचा उड़ने के लिए जड़ों से जुड़े रहना आवश्यक है।", "To soar high in life, staying grounded in humility and values is essential.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("सूरज की तरह चमकने के लिए पहले सूर्य की तरह तपना भी पड़ता है।", "If you want to shine like the sun, first learn to work with its steady fire.", "Dr. A.P.J. Abdul Kalam"),
        ThoughtOfTheDay("स्वच्छ लेखन और स्पष्ट विचार परीक्षा में आधे युद्ध को पहले ही जीत लेते हैं।", "Neat handwriting and clear thinking win half the exam battle before it begins.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("आत्मविश्वास, अनुशासन और करुणा—इन तीनों का संगम ही आदर्श विद्यार्थी है।", "Confidence, discipline, and compassion—together they shape an ideal student.", "Saraswati Vidya Mandir"),
        ThoughtOfTheDay("साहस, सत्य और सेवा—सरस्वती शिशु विद्या मंदिर के विद्यार्थियों की यही पहचान है।", "Courage, truth, and service—these shine as the hallmark of every Saraswati student.", "Saraswati Vidya Mandir"),
    )

    val VOCABULARY_BANK = listOf(
        WordOfTheDay("Perseverance", "per-suh-VEER-uhns", "Continued effort to achieve something despite difficulty or delay.", "दृढ़ता / लगन", "Her perseverance in mathematics earned her first rank in the board exam."),
        WordOfTheDay("Curiosity", "kyoor-ee-OS-i-tee", "A strong desire to know, explore, or learn something new.", "जिज्ञासा / जानने की इच्छा", "Curiosity turned a simple science question into an award-winning project."),
        WordOfTheDay("Integrity", "in-TEG-ri-tee", "The quality of being honest and having strong moral principles.", "ईमानदारी / सत्यनिष्ठा", "The teacher praised Aarav’s integrity for returning the lost wallet."),
        WordOfTheDay("Diligent", "DIL-i-juhnt", "Showing careful, steady effort in your studies or duties.", "मेहनती / परिश्रमी", "A diligent student revises every subject a little every single day."),
        WordOfTheDay("Resilience", "ri-ZIL-yuhns", "The ability to recover quickly from setbacks or difficulties.", "सहनशीलता / पुनः संभलने की क्षमता", "Resilience helped the school team win after losing the opening set."),
        WordOfTheDay("Empathy", "EM-puh-thee", "The ability to understand and share the feelings of another person.", "सहानुभूति / संवेदनशीलता", "Empathy helps classmates support one another during tough times."),
        WordOfTheDay("Innovation", "in-uh-VAY-shuhn", "The introduction of new ideas, methods, or creative solutions.", "नवाचार / नई खोज", "Their solar water purifier won first prize for practical innovation."),
        WordOfTheDay("Humility", "hyoo-MIL-i-tee", "A modest, respectful attitude without pride or arrogance.", "विनम्रता", "True scholars carry deep knowledge with quiet humility."),
        WordOfTheDay("Gratitude", "GRAT-i-tood", "A sincere feeling of thankfulness and appreciation.", "कृतज्ञता / आभार", "Students expressed gratitude to their teachers on Guru Purnima."),
        WordOfTheDay("Punctual", "PUNGK-choo-uhl", "Always arriving or completing work exactly on time.", "समय का पाबंद", "Being punctual for morning assembly sets a calm tone for the day."),
        WordOfTheDay("Eloquent", "EL-uh-kwuhnt", "Fluent, clear, and persuasive in speaking or writing.", "वाक्पटु / प्रभावशाली वक्ता", "She delivered an eloquent speech on Republic Day."),
        WordOfTheDay("Harmony", "HAR-muh-nee", "A state of peaceful agreement, balance, and cooperation.", "सद्भाव / सामंजस्य", "Students from all houses worked together in complete harmony."),
        WordOfTheDay("Meticulous", "muh-TIK-yuh-luhs", "Showing great attention to detail; very careful and precise.", "अति सावधान / सूक्ष्मदर्शी", "Meticulous labelling makes every biology diagram easy to score."),
        WordOfTheDay("Lucid", "LOO-sid", "Expressed clearly and easy to understand.", "स्पष्ट / सुबोध", "The science teacher gave a lucid explanation of refraction."),
        WordOfTheDay("Versatile", "VUR-suh-tul", "Able to adapt or perform well in many different activities.", "बहुमुखी प्रतिभा वाला", "She is a versatile student who excels in chess, debate, and physics."),
        WordOfTheDay("Steadfast", "STED-fast", "Firmly loyal, steady, and unwavering in purpose.", "अटल / दृढ़", "He remained steadfast in his daily morning study routine."),
        WordOfTheDay("Fortitude", "FOR-ti-tood", "Courage and quiet strength in facing pain or adversity.", "धैर्य / सहनशक्ति", "She prepared with remarkable fortitude despite an ankle injury."),
        WordOfTheDay("Conscientious", "kon-shee-EN-shuhs", "Wishing to do one’s duty thoroughly and honestly.", "कर्तव्यनिष्ठ", "A conscientious monitor keeps the classroom neat without reminders."),
        WordOfTheDay("Holistic", "hoh-LIS-tik", "Developing the whole person—mind, body, and character together.", "समग्र / सर्वांगीण", "SARASWATI focuses on holistic education beyond rote marks."),
        WordOfTheDay("Clarity", "KLAR-i-tee", "The quality of being clear, coherent, and easy to understand.", "स्पष्टता", "Drawing a neat diagram brings clarity to every physics answer."),
        WordOfTheDay("Dedication", "ded-i-KAY-shuhn", "Wholehearted commitment to a task or purpose.", "समर्पण / निष्ठा", "With quiet dedication, she solved fifty math problems each week."),
        WordOfTheDay("Illuminate", "ih-LOO-muh-nayt", "To light up or make a difficult idea clear.", "प्रकाशित करना / स्पष्ट करना", "Real-world examples illuminate abstract algebra formulas."),
        WordOfTheDay("Legacy", "LEG-uh-see", "Something valuable handed down from an earlier generation.", "विरासत / धरोहर", "Our school carries a proud legacy of discipline and service."),
        WordOfTheDay("Thrive", "THRYVE", "To grow strongly, flourish, and succeed.", "फलना-फूलना / प्रगति करना", "Students thrive in classrooms filled with curiosity and kindness."),
        WordOfTheDay("Zenith", "ZEE-nith", "The highest point or peak of achievement.", "चरम शिखर / शीर्ष बिंदु", "Disciplined effort carried the school choir to its zenith."),
    )

    fun getDailySpotlight(date: Date = Date()): DailySpotlight {
        val cal = Calendar.getInstance().apply { time = date }
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val yearOffset = cal.get(Calendar.YEAR) * 37
        val thought = SUVICHAR_BANK[(dayOfYear + yearOffset) % SUVICHAR_BANK.size]
        val word = VOCABULARY_BANK[(dayOfYear * 3 + yearOffset) % VOCABULARY_BANK.size]
        val formatted = SimpleDateFormat("EEE, dd MMM yyyy", Locale.ENGLISH).format(date)
        return DailySpotlight(
            thought = thought,
            word = word,
            formattedDate = formatted,
            dayIndex = dayOfYear,
        )
    }
}
