package com.example.data

data class DictionaryEntry(
    val word: String,
    val partOfSpeech: String,
    val englishMeaning: String,
    val translations: Map<String, String>,
    val exampleSentence: String,
    val topicTag: String
) {
    fun meaningFor(language: SupportedLanguage): String =
        translations[language.code] ?: translations["hi"] ?: englishMeaning
}

object OfflineDictionary {

    private val entriesList: List<DictionaryEntry> = listOf(
        entry("good", "Adjective", "High quality, virtuous, fine, satisfactory", "अच्छा, उत्तम, बढ़िया, भला", "चांगला, उत्तम", "நல்ல", "మంచి", "ভালো", "સારું", "Bueno", "Bon", "Gut", "جيد", "良い", "Good design simplifies daily reading.", "General"),
        entry("document", "Noun", "Written record, official paper, digital file", "दस्तावेज़, अभिलेख, कागज़ात", "दस्तऐवज", "ஆவணம்", "పత్రం", "নথি", "દસ્તાવેજ", "Documento", "Document", "Dokument", "وثيقة", "文書", "Please review the signed document carefully.", "Office"),
        entry("privacy", "Noun", "Confidentiality, personal seclusion, freedom from intrusion", "गोपनीयता, एकांतता, निजता", "गोपनीयता", "தனியுரிமை", "గోప్యత", "গোপনীয়তা", "ગોપનીયતા", "Privacidad", "Confidentialité", "Datenschutz", "الخصوصية", "プライバシー", "Offline-first storage protects reader privacy.", "Tech"),
        entry("archive", "Noun", "Historical collection, record vault, repository", "अभिलेखागार, संग्रहालय, पुरालेख", "संग्रहालय", "ஆவணக்காப்பகம்", "భాండాగారం", "সংগ্রহশালা", "સંગ્રહાલય", "Archivo", "Archive", "Archiv", "أرشيف", "アーカイブ", "The archival folio remained crisp for decades.", "Academic"),
        entry("annotate", "Verb", "Add notes, comment, mark up text", "टिप्पणी करना, व्याख्या जोड़ना, चिह्नित करना", "टीप जोडणे", "குறிப்பு சேர்", "వ్యాఖ్య జోడించు", "টীকা যোগ করা", "નોંધ ઉમેરવી", "Anotar", "Annoter", "Kommentieren", "يشرح", "注釈を付ける", "Scholars annotate key paragraphs while reading.", "Academic"),
        entry("redaction", "Noun", "Permanent masking, censoring, hiding sensitive text", "गोपनीय छिपाव, सेंसर करना, संपादन", "गोपनीय मजकूर लपवणे", "தகவல் மறைப்பு", "గోప్యత తొలగింపు", "গোপন অংশ মুছে ফেলা", "ગોપનીય માહિતી છુપાવવી", "Redacción", "Caviardage", "Schwärzung", "حجب", "墨消し", "Apply redaction before distributing legal briefs.", "Legal"),
        entry("synthesis", "Noun", "Combination of ideas, integration, unified whole", "संश्लेषण, संयोजन, समन्वय", "संश्लेषण", "தொகுப்பு", "సంశ్లేషణ", "সংশ্লেষণ", "સંશ્લેષણ", "Síntesis", "Synthèse", "Synthese", "توليف", "統合", "Her essay achieved a clear synthesis of both theories.", "Academic"),
        entry("perspicacious", "Adjective", "Sharp-minded, insightful, perceptive, discerning", "सूक्ष्मदर्शी, तीक्ष्णबुद्धि, समझदार", "तीक्ष्णबुद्धी", "நுண்ணறிவுள்ள", "సూక్ష్మబుద్ధిగల", "সূক্ষ্মদর্শী", "સૂક્ષ્મદર્શી", "Perspicaz", "Perspicace", "Scharfsinnig", "ثاقب البصيرة", "洞察力のある", "A perspicacious editor spots structural flaws immediately.", "Literature"),
        entry("ephemeral", "Adjective", "Short-lived, fleeting, temporary, momentary", "क्षणभंगुर, अस्थायी, अल्पकालिक", "क्षणभंगुर", "நிலையற்ற", "క్షణికమైన", "ক্ষণস্থায়ী", "ક્ષણભંગુર", "Efímero", "Éphémère", "Vergänglich", "عابر", "儚い", "Morning mist over the valley is ephemeral.", "Literature"),
        entry("ubiquitous", "Adjective", "Found everywhere, omnipresent, universal", "सर्वव्यापी, हर जगह मौजूद, सर्वत्र", "सर्वव्यापी", "எங்கும் நிறைந்த", "సర్వవ్యాప్త", "সর্বব্যাপী", "સર્વવ્યાપી", "Ubicuo", "Omniprésent", "Allgegenwärtig", "منتشر في كل مكان", "至る所にある", "Portable PDF files have become ubiquitous in education.", "Academic"),
        entry("resilient", "Adjective", "Quick to recover, strong, adaptable, tough", "लचीला, सहनशील, मजबूत, जुझारू", "लवचिक", "மீள்திறன் கொண்ட", "దృఢమైన", "স্থিতিস্থাপক", "લવચીક", "Resiliente", "Résilient", "Widerstandsfähig", "مرن", "回復力のある", "Offline tools stay resilient without internet access.", "General"),
        entry("lucid", "Adjective", "Clear, easy to understand, transparent, articulate", "स्पष्ट, सुस्पष्ट, सरल, साफ", "स्पष्ट", "தெளிவான", "స్పష్టమైన", "স্পষ্ট", "સ્પષ્ટ", "Lúcido", "Lucide", "Klar", "واضح", "明快な", "The guide offers a lucid summary of contract law.", "Literature"),
        entry("eloquent", "Adjective", "Fluent, persuasive, expressive, articulate", "वाक्पटु, प्रभावशाली, सुवक्ता", "अस्खलित", "சொல்வன்மை மிக்க", "వాక్చాతుర్యం గల", "বাগ্মী", "વાક્પટુ", "Elocuente", "Éloquent", "Redegewandt", "بليغ", "雄弁な", "Her closing argument was concise and eloquent.", "Literature"),
        entry("pragmatic", "Adjective", "Practical, realistic, sensible, down-to-earth", "व्यावहारिक, यथार्थवादी, प्रयोगात्मक", "व्यावहारिक", "நடைமுறை சார்ந்த", "ఆచరణాత్మక", "বাস্তববাদী", "વ્યવહારુ", "Pragmático", "Pragmatique", "Pragmatisch", "عملي", "実用的な", "We chose a pragmatic offline architecture.", "Business"),
        entry("algorithm", "Noun", "A step-by-step procedure for solving a computation problem.", "कलन विधि / एल्गोरिथ्म", "अल्गोरिदम", "வழிமுறை", "అల్గారిథమ్", "অ্যালগরিদম", "અલ્ગોરિધમ", "Algoritmo", "Algorithme", "Algorithmus", "خوارزمية", "アルゴリズム", "Spaced repetition uses a memory scheduling algorithm.", "Tech"),
        entry("encryption", "Noun", "Converting data into secure ciphertext to prevent unauthorized access.", "कूटलेखन / एन्क्रिप्शन", "कूटबद्धता", "மறைகுறியாக்கம்", "గూఢలిపీకరణ", "এনক্রিপশন", "એન્ક્રિપ્શન", "Cifrado", "Chiffrement", "Verschlüsselung", "تشفير", "暗号化", "AES-256 encryption safeguards confidential PDF files.", "Tech"),
        entry("jurisdiction", "Noun", "The official legal power to make decisions and judgments.", "अधिकार क्षेत्र", "अधिकारक्षेत्र", "அதிகார வரம்பு", "అధికార పరిధి", "আওতা", "અધિકારક્ષેત્ર", "Jurisdicción", "Juridiction", "Gerichtsbarkeit", "اختصاص قضائي", "管轄権", "Check the governing jurisdiction clause on page four.", "Legal"),
        entry("clause", "Noun", "A distinct article or stipulation in a formal treaty or contract.", "खंड / धारा", "कलम", "பிரிவு", "నిబంధన", "ধারা", "કલમ", "Cláusula", "Clause", "Klausel", "بند", "条項", "Highlight every indemnity clause before signing.", "Legal"),
        entry("compliance", "Noun", "The action of conforming to rules, standards, or policies.", "अनुपालन", "अनुपालन", "இணக்கம்", "సమ్మతి", "সম্মতি", "પાલન", "Cumplimiento", "Conformité", "Einhaltung", "الامتثال", "法令遵守", "Quarterly audits verify regulatory compliance.", "Business"),
        entry("revenue", "Noun", "Total income generated by an organization before expenses.", "राजस्व", "महसूल", "வருவாய்", "ఆదాయం", "রাজস্ব", "આવક", "Ingresos", "Revenu", "Umsatz", "الإيرادات", "収益", "Annual revenue grew eighteen percent year over year.", "Finance"),
        entry("liquidity", "Noun", "The availability of liquid assets that can quickly convert to cash.", "तरलता", "तरलता", "பணப்புழக்கம்", "ద్రవ్యత", "তারল্য", "પ્રવાહિતા", "Liquidez", "Liquidité", "Liquidität", "السيولة", "流動性", "Strong liquidity buffers a firm during downturns.", "Finance"),
        entry("hypothesis", "Noun", "A proposed explanation made as a starting point for investigation.", "परिकल्पना", "गृहीतक", "கருதுகோள்", "పరికల్పన", "অনুমান", "પૂર્વધારણા", "Hipótesis", "Hypothèse", "Hypothese", "فرضية", "仮説", "Experimental data confirmed the initial hypothesis.", "Science"),
        entry("catalyst", "Noun", "A substance or event that speeds up a significant change.", "उत्प्रेरक", "उत्प्रेरक", "வினையூக்கி", "ఉత్ప్రేరకం", "অনুঘটক", "ઉત્પ્રેરક", "Catalizador", "Catalyseur", "Katalysator", "محفز", "触媒", "Digital libraries became a catalyst for remote study.", "Science"),
        entry("empirical", "Adjective", "Based on observation or experience rather than pure theory.", "अनुभवजन्य", "अनुभवजन्य", "அனுபவபூர்வமான", "అనుభవపూర్వక", "অভিজ্ঞতামূলক", "અનુભવજન્ય", "Empírico", "Empirique", "Empirisch", "تجريبي", "経験的な", "Empirical evidence supports active recall flashcards.", "Science"),
        entry("cognitive", "Adjective", "Relating to mental processes of perception, memory, and reasoning.", "संज्ञानात्मक", "संज्ञानात्मक", "அறிவாற்றல்", "అభిజ్ఞా", "জ্ঞানীয়", "જ્ઞાનાત્મક", "Cognitivo", "Cognitif", "Kognitiv", "معرفي", "認知の", "Audio listening reduces visual cognitive fatigue.", "Science"),
        entry("comprehension", "Noun", "The ability to understand the meaning of written or spoken text.", "समझ / बोध", "आकलन", "புரிதல்", "అవగాహన", "বোধগম্যতা", "સમજણ", "Comprensión", "Compréhension", "Verständnis", "فهم", "理解力", "Tap-to-meaning boosts reading comprehension immediately.", "Academic"),
        entry("retention", "Noun", "Continued possession or remembering of learned knowledge.", "धारण / स्मरणशक्ति", "स्मरणशक्ती", "நினைவாற்றல்", "నిలుపుదల", "ধারণক্ষমতা", "યાદશક્તિ", "Retención", "Rétention", "Merkfähigkeit", "الاحتفاظ", "記憶保持", "Spaced repetition maximizes long-term vocabulary retention.", "Academic"),
        entry("summary", "Noun", "A brief statement capturing the main points of a text.", "सारांश", "सारांश", "சுருக்கம்", "సారాంశం", "সারাংশ", "સારાંશ", "Resumen", "Résumé", "Zusammenfassung", "ملخص", "要約", "Read the AI summary before diving into fifty pages.", "General"),
        entry("translate", "Verb", "To express the sense of words or text in another language.", "अनुवाद करना", "भाषांतर करणे", "மொழிபெயர்", "అనువదించు", "অনুবাদ করা", "અનુવાદ કરવો", "Traducir", "Traduire", "Übersetzen", "يترجم", "翻訳する", "Translate dense paragraphs into your native language.", "General"),
        entry("knowledge", "Noun", "Facts, information, and skills acquired through learning.", "ज्ञान", "ज्ञान", "அறிவு", "జ్ఞానం", "জ্ঞান", "જ્ઞાન", "Conocimiento", "Connaissance", "Wissen", "معرفة", "知識", "Curated notes turn passive reading into durable knowledge.", "General"),
        entry("strategy", "Noun", "A thoughtful plan designed to achieve a long-term goal.", "रणनीति", "धोरण", "உத்தி", "వ్యూహం", "কৌশল", "વ્યૂહરચના", "Estrategia", "Stratégie", "Strategie", "استراتيجية", "戦略", "Review your reading strategy before exam week.", "Business"),
        entry("paradigm", "Noun", "A typical pattern, framework, or model of thinking.", "प्रतिमान / आदर्श", "नमुना", "மாதிரி", "నమూనా", "দৃষ্টান্ত", "નમૂનો", "Paradigma", "Paradigme", "Paradigma", "نموذج", "パラダイム", "On-device OCR created a new paradigm for paper archives.", "Academic"),
        entry("nuance", "Noun", "A subtle distinction or variation in meaning or tone.", "सूक्ष्म अंतर", "सूक्ष्म फरक", "நுட்பமான வேறுபாடு", "సూక్ష్మ భేదం", "সূক্ষ্ম পার্থক্য", "સૂક્ષ્મ તફાવત", "Matiz", "Nuance", "Nuance", "فارق دقيق", "ニュアンス", "Good translations preserve every cultural nuance.", "Literature"),
        entry("concise", "Adjective", "Giving a lot of information clearly in very few words.", "संक्षिप्त", "संक्षिप्त", "சுருக்கமான", "సంక్షిప్త", "সংক্ষিপ্ত", "સંક્ષિપ્ત", "Conciso", "Concis", "Prägnant", "موجز", "簡潔な", "Keep sticky notes concise and searchable.", "Literature"),
        entry("integrity", "Noun", "The quality of being honest, intact, and uncorrupted.", "अखंडता / ईमानदारी", "प्रामाणिकपणा", "நேர்மை", "సమగ్రత", "সততা", "અખંડિતતા", "Integridad", "Intégrité", "Integrität", "نزاهة", "誠実さ", "Flattening preserves form integrity when exporting PDFs.", "Legal"),
        entry("benchmark", "Noun", "A standard or point of reference against which things are measured.", "मानदंड", "मानदंड", "அளவுகோல்", "ప్రమాణం", "মানদণ্ড", "માપદંડ", "Referencia", "Référence", "Maßstab", "معيار", "基準", "This report sets the benchmark for energy efficiency.", "Business"),
        entry("manuscript", "Noun", "An author's original text before final publication.", "पांडुलिपि", "हस्तलिखित", "கையெழுத்துப் பிரதி", "రాతప్రతి", "পাণ্ডুলিপি", "હસ્તપ્રત", "Manuscrito", "Manuscrit", "Manuskript", "مخطوطة", "原稿", "Proofread the manuscript in sepia book view.", "Literature"),
        entry("citation", "Noun", "A quotation from or reference to an authoritative source.", "उद्धरण", "संदर्भ", "மேற்கோள்", "ఉల్లేఖనం", "উদ্ধৃতি", "સંદર્ભ", "Cita", "Citation", "Zitat", "اقتباس", "引用", "Every highlight keeps its page number for easy citation.", "Academic"),
        entry("architecture", "Noun", "The complex structure and organization of a building or system.", "वास्तुकला / संरचना", "वास्तुकला", "கட்டிடக்கலை", "నిర్మాణ శైలి", "স্থাপত্য", "સ્થાપત્ય", "Arquitectura", "Architecture", "Architektur", "هندسة معمارية", "建築・構造", "Clean architecture keeps local storage fast and reliable.", "Tech"),
        entry("sustainable", "Adjective", "Able to be maintained at a steady level without exhausting resources.", "टिकाऊ / सतत", "शाश्वत", "நிலையான", "స్థిరమైన", "টেকসই", "ટકાઉ", "Sostenible", "Durable", "Nachhaltig", "مستدام", "持続可能な", "Digital study workflows promote sustainable paperless habits.", "Science"),
        entry("perspective", "Noun", "A point of view or geometric representation of spatial depth.", "दृष्टिकोण / परिप्रेक्ष्य", "दृष्टिकोन", "பார்வை", "దృక్కోణం", "দৃষ্টিভঙ্গি", "દ્રષ્ટિકોણ", "Perspectiva", "Perspective", "Perspektive", "منظور", "視点・遠近法", "Auto-perspective correction straightens angled camera scans.", "General"),
        entry("biometric", "Adjective", "Relating to physical traits like fingerprints used for authentication.", "जैवमितीय / बायोमेट्रिक", "बायोमेट्रिक", "உயிரியல் அடையாளம்", "బయోమెట్రిక్", "বায়োমেট্রিক", "બાયોમેટ્રિક", "Biométrico", "Biométrique", "Biometrisch", "بيومتري", "生体認証の", "Enable biometric lock to guard private financial statements.", "Tech"),
        entry("velocity", "Noun", "The speed of something moving in a given direction.", "वेग", "वेग", "திசைவேகம்", "వేగం", "বেগ", "વેગ", "Velocidad", "Vélocité", "Geschwindigkeit", "سرعة", "速度", "Adjust auto-scroll velocity for hands-free reading.", "Science"),
        entry("equilibrium", "Noun", "A state in which opposing forces or influences are balanced.", "संतुलन", "समतोल", "சமநிலை", "సమతుల్యత", "ভারসাম্য", "સંતુલન", "Equilibrio", "Équilibre", "Gleichgewicht", "توازن", "均衡", "Market equilibrium shifts when supply contracts.", "Finance"),
        entry("vernacular", "Noun", "The everyday language spoken by ordinary people in a region.", "स्थानीय भाषा", "स्थानिक भाषा", "வட்டார மொழி", "స్థానిక భాష", "আঞ্চলিক ভাষা", "સ્થાનિક ભાષા", "Vernáculo", "Vernaculaire", "Umgangssprache", "اللغة العامية", "日常語", "Switch dictionary settings to your preferred vernacular.", "Literature"),
        entry("meticulous", "Adjective", "Showing great attention to detail; very careful and precise.", "सूक्ष्म / अति सावधान", "काटेकोर", "நுணுக்கமான", "ఖచ్చితమైన", "খুঁটিনাটি", "ઝીણવટભર્યું", "Meticuloso", "Méticuleux", "Akribisch", "دقيق", "細心の", "Meticulous note-taking pays off during final revisions.", "Literature"),
        entry("ambiguous", "Adjective", "Open to more than one interpretation; not having one obvious meaning.", "अस्पष्ट / द्विअर्थी", "संदिग्ध", "தெளிவற்ற", "అస్పష్టమైన", "দ্ব্যর্থবোধক", "અસ્પષ્ટ", "Ambiguo", "Ambigu", "Mehrdeutig", "غامض", "曖昧な", "Clarify ambiguous wording before approving the contract.", "Legal"),
        entry("deduction", "Noun", "Drawing a logical conclusion from general principles.", "निगमन / निष्कर्ष", "निष्कर्ष", "தர்க்க முடிவு", "తార్కిక నిర్ణయం", "সিদ্ধান্ত", "નિષ્કર્ષ", "Deducción", "Déduction", "Schlussfolgerung", "استنتاج", "演繹", "Careful deduction reveals the underlying cause.", "Academic"),
        entry("innovation", "Noun", "A new method, idea, or product that creates meaningful value.", "नवाचार", "नवकल्पना", "புதுமை", "ఆవిష్కరణ", "উদ্ভাবন", "નવીનતા", "Innovación", "Innovation", "Innovation", "ابتكار", "革新", "Continuous innovation improves accessibility for every learner.", "Business"),
        entry("serenity", "Noun", "The state of being calm, peaceful, and untroubled.", "शांति / निर्मलता", "शांतता", "அமைதி", "ప్రశాంతత", "প্রশান্তি", "શાંતિ", "Serenidad", "Sérénité", "Gelassenheit", "سكينة", "静けさ", "Warm sepia paper tones bring serenity to evening reading.", "Literature"),
        entry("focus", "Noun", "The center of concentrated interest, effort, or clarity.", "ध्यान / केंद्र", "लक्ष", "கவனம்", "దృష్టి", "মনোযোগ", "ધ્યાન", "Enfoque", "Concentration", "Fokus", "تركيز", "集中", "Reflow mode removes clutter to sharpen reading focus.", "General"),
        entry("clarity", "Noun", "The quality of being coherent, transparent, and intelligible.", "स्पष्टता", "स्पष्टता", "தெளிவு", "స్పష్టత", "স্পষ্টতা", "સ્પષ્ટતા", "Claridad", "Clarté", "Klarheit", "وضوح", "明瞭さ", "Contrast booster restores clarity to faded scans.", "General"),
        entry("wisdom", "Noun", "Sound judgment rooted in deep experience and understanding.", "बुद्धिमत्ता / विवेक", "शहाणपण", "ஞானம்", "వివేకం", "প্রজ্ঞા", "વિવેક", "Sabiduría", "Sagesse", "Weisheit", "حكمة", "知恵", "Books preserve the shared wisdom of generations.", "Literature"),
        entry("chapter", "Noun", "A main division of a book or structured manuscript.", "अध्याय", "प्रकरण", "அத்தியாயம்", "అధ్యాయం", "অধ্যায়", "પ્રકરણ", "Capítulo", "Chapitre", "Kapitel", "فصل", "章", "Jump to any chapter using the table of contents.", "General"),
        entry("index", "Noun", "An alphabetical or structured guide to topics in a document.", "सूचकांक / अनुक्रमणिका", "निर्देशांक", "பொருளடக்கம்", "సూచిక", "সূচীপত্র", "અનુક્રમણિકા", "Índice", "Index", "Verzeichnis", "فهرس", "索引", "Full-text search scans the entire library index offline.", "Academic"),
        entry("margin", "Noun", "The blank border surrounding printed text on a page.", "हाशिया / किनारा", "समास", "விளிம்பு", "అంచు", "প্রান্ত", "હાંસિયો", "Margen", "Marge", "Rand", "هامش", "余白", "Auto-crop trims wide white margins on smaller screens.", "General"),
        entry("vocabulary", "Noun", "The body of words known or used by a person or discipline.", "शब्दावली", "शब्दसंग्रह", "சொற்களஞ்சியம்", "పదజాలం", "শব্দভাণ্ডার", "શબ્દભંડોળ", "Vocabulario", "Vocabulaire", "Wortschatz", "مفردات", "語彙", "Export your vocabulary vault as a numbered PDF list.", "Academic"),
        entry("revision", "Noun", "Reviewing and practicing previously studied material.", "पुनरावृत्ति / दोहराव", "उजळणी", "மீள்பார்வை", "పునశ్చరణ", "পুনরালোচনা", "પુનરાવર્તન", "Repaso", "Révision", "Wiederholung", "مراجعة", "復習", "Use audio revision mode during your daily commute.", "Academic"),
        entry("security", "Noun", "Protection of sensitive files and information from threats.", "सुरक्षा", "सुरक्षा", "பாதுகாப்பு", "భద్రత", "নিরাপত্তা", "સુરક્ષા", "Seguridad", "Sécurité", "Sicherheit", "أمان", "セキュリティ", "Local password locking ensures end-to-end file security.", "Tech"),
        entry("signature", "Noun", "A person's handwritten mark signifying approval or identity.", "हस्ताक्षर", "स्वाक्षरी", "கையொப்பம்", "సంతకం", "স্বাক্ষর", "સહી", "Firma", "Signature", "Unterschrift", "توقيع", "署名", "Place your saved signature onto any contract page.", "Office"),
        entry("welcome", "Interjection", "A warm greeting expressing pleasure at someone's arrival.", "स्वागत", "स्वागत", "வரவேற்கிறோம்", "స్వాగతం", "স্বাগতম", "સ્વાગત", "Bienvenido", "Bienvenue", "Willkommen", "أهلاً", "ようこそ", "Welcome to your offline reading studio.", "General"),
        entry("reading", "Noun", "The process of looking at written symbols and grasping their meaning.", "पठन / पढ़ना", "वाचन", "வாசிப்பு", "చదవడం", "পড়া", "વાંચન", "Lectura", "Lecture", "Lesen", "قراءة", "読書", "Daily reading strengthens focus and clarity.", "General"),
        entry("storage", "Noun", "The retention and safe keeping of digital files or data.", "भंडारण", "साठवणूक", "சேமிப்பு", "నిల్వ", "সঞ্চয়", "સંગ્રહ", "Almacenamiento", "Stockage", "Speicher", "تخزين", "保存", "Local storage keeps your files accessible offline.", "Tech"),
        entry("highlight", "Verb", "To mark important text with color so it stands out clearly.", "हाइलाइट करना / प्रमुख बनाना", "अधोरेखित करणे", "முக்கியப்படுத்து", "ముఖ్యాంశం చేయి", "চিহ্নিত করা", "હાઇલાઇટ કરવું", "Resaltar", "Surligner", "Markieren", "تمييز", "強調する", "Highlight key formulas for rapid exam review.", "Academic"),
        entry("bookmark", "Noun", "A saved marker used to return quickly to a specific page.", "बुकमार्क / पृष्ठ चिह्न", "बुकमार्क", "புத்தகக்குறி", "బుక్‌మార్క్", "বুকমার্ক", "બુકમાર્ક", "Marcador", "Signet", "Lesezeichen", "إشارة مرجعية", "しおり", "Add a bookmark before closing a long chapter.", "General"),
        entry("comment", "Noun", "A written or spoken remark expressing an observation or note.", "टिप्पणी", "टिप्पणी", "கருத்து", "వ్యాఖ్య", "মন্তব্য", "ટિપ્પણી", "Comentario", "Commentaire", "Kommentar", "تعليق", "コメント", "Attach a voice comment directly to the margin.", "General"),
        entry("private", "Adjective", "Belonging to or restricted to one person; confidential.", "निजी / गोपनीय", "खाजगी", "தனிப்பட்ட", "వ్యక్తిగత", "ব্যক্তিগত", "ખાનગી", "Privado", "Privé", "Privat", "خاص", "私的な", "Keep private tax records encrypted on device.", "General"),
        entry("device", "Noun", "An electronic tool or piece of equipment made for a specific purpose.", "उपकरण / डिवाइस", "उपकरण", "சாதனம்", "పరికరం", "যন্ত্র", "ઉપકરણ", "Dispositivo", "Appareil", "Gerät", "جهاز", "端末", "Your device processes OCR without cloud uploads.", "Tech"),
        entry("dictionary", "Noun", "A reference work listing words with their meanings and translations.", "शब्दकोश", "शब्दकोश", "அகராதி", "నిఘంటువు", "অভিধান", "શબ્દકોશ", "Diccionario", "Dictionnaire", "Wörterbuch", "قاموس", "辞書", "Tap any word to open the inbuilt dictionary.", "Academic"),
        entry("language", "Noun", "A structured system of spoken or written human communication.", "भाषा", "भाषा", "மொழி", "భాష", "ভাষা", "ભાષા", "Idioma", "Langue", "Sprache", "لغة", "言語", "Choose Hindi or another global language in settings.", "General"),
        entry("duplicate", "Noun", "An exact copy or repeated entry of an existing item.", "प्रतिलिपि / दोहराव", "नक्कल", "நகல்", "నకలు", "অনুলিপি", "નકલ", "Duplicado", "Doublon", "Duplikat", "مكرر", "重複", "Automatic duplicate prevention keeps vocabulary tidy.", "General"),
        entry("effortless", "Adjective", "Requiring little or no visible physical or mental exertion.", "सहज / बिना प्रयास", "सहज", "எளிதான", "సులభమైన", "অনায়াস", "સહજ", "Sin esfuerzo", "Sans effort", "Mühelos", "سهل", "楽な", "Warm sepia paper makes night reading effortless.", "Literature"),
        entry("assistant", "Noun", "A helper or smart tool that supports you in completing tasks.", "सहायक", "सहाय्यक", "உதவியாளர்", "సహాయకుడు", "সহকারী", "સહાયક", "Asistente", "Assistant", "Assistent", "مساعد", "アシスタント", "Use the AI assistant to summarize long reports.", "Office"),
        entry("question", "Noun", "A sentence worded to elicit information or clarification.", "प्रश्न / सवाल", "प्रश्न", "கேள்வி", "ప్రశ్న", "প্রশ্ন", "પ્રશ્ન", "Pregunta", "Question", "Frage", "سؤال", "質問", "Ask a focused question about any chapter.", "General"),
        entry("executive", "Adjective", "Relating to high-level decision making and leadership summaries.", "कार्यकारी", "कार्यकारी", "நிர்வாக", "కార్యనిర్వాహక", "নির্বাহী", "કાર્યકારી", "Ejecutivo", "Exécutif", "Führungs-", "تنفيذي", "幹部の", "Generate an executive summary in seconds.", "Business"),
        entry("simplify", "Verb", "To make something easier to do or understand.", "सरल बनाना", "सोपे करणे", "எளிதாக்கு", "సులభతరం చేయి", "সহজ করা", "સરળ બનાવવું", "Simplificar", "Simplifier", "Vereinfachen", "يبسط", "簡略化する", "Simplify dense technical jargon into plain language.", "General"),
        entry("passage", "Noun", "A short extract or section from a book, article, or speech.", "गद्यांश / अंश", "उतारा", "பத்தி", "భాగం", "অংশ", "ફકરો", "Pasaje", "Passage", "Abschnitt", "مقطع", "一節", "Highlight a complex passage to translate it.", "Literature"),
        entry("paragraph", "Noun", "A distinct section of writing focused on a single theme.", "अनुच्छेद / पैराग्राफ", "परिच्छेद", "பத்தி", "పేరా", "অনুচ্ছেদ", "ફકરો", "Párrafo", "Paragraphe", "Absatz", "فقرة", "段落", "Each paragraph builds logically on the previous idea.", "Academic"),
        entry("sentence", "Noun", "A complete grammatical unit of words conveying a thought.", "वाक्य", "वाक्य", "வாக்கியம்", "వాక్యం", "বাক্য", "વાક્ય", "Oración", "Phrase", "Satz", "جملة", "文", "Audiobook mode highlights each sentence live.", "Academic"),
        entry("contrast", "Noun", "The difference in brightness or tone that makes text clearer.", "विपरीतता / कंट्रास्ट", "विरोधाभास", "மாறுபாடு", "వైరుధ్యం", "বৈসাদৃশ্য", "વિરોધાભાસ", "Contraste", "Contraste", "Kontrast", "تباين", "コントラスト", "Increase contrast to sharpen faded scanned pages.", "General"),
        entry("passive", "Adjective", "Accepting or observing without active participation.", "निष्क्रिय", "निष्क्रिय", "செயலற்ற", "నిష్క్రియ", "নিষ্ক্রিয়", "નિષ્ક્રિય", "Pasivo", "Passif", "Passiv", "سلبي", "受動的な", "Turn passive reading into active recall practice.", "Academic"),
        entry("active", "Adjective", "Engaging directly with energy, focus, and participation.", "सक्रिय", "सक्रिय", "சுறுசுறுப்பான", "చురుకైన", "সক্রিয়", "સક્રિય", "Activo", "Actif", "Aktiv", "نشط", "積極的な", "Active recall strengthens memory far better than rereading.", "Academic"),
        entry("durable", "Adjective", "Able to last a long time without losing strength or value.", "टिकाऊ / स्थायी", "टिकाऊ", "நீடித்த", "మన్నికైన", "টেকসই", "ટકાઉ", "Duradero", "Durable", "Dauerhaft", "متين", "耐久性のある", "Notes transform quick impressions into durable knowledge.", "General"),
        entry("protect", "Verb", "To keep safe from harm, loss, or unauthorized viewing.", "रक्षा करना / सुरक्षित रखना", "संरक्षण करणे", "பாதுகா", "రక్షించు", "রক্ষা করা", "રક્ષણ કરવું", "Proteger", "Protéger", "Schützen", "يحمي", "保護する", "Protect confidential documents with AES-256 encryption.", "General"),
        entry("confidential", "Adjective", "Intended to be kept secret or strictly restricted.", "गोपनीय", "गोपनीय", "ரகசியமான", "రహస్యమైన", "গোপনীয়", "ખાનગી", "Confidencial", "Confidentiel", "Vertraulich", "سري", "機密の", "Stamp confidential briefs before sharing externally.", "Office"),
        entry("permanent", "Adjective", "Lasting or remaining unchanged indefinitely.", "स्थायी", "कायमस्वरूपी", "நிரந்தரமான", "శాశ్వత", "স্থায়ী", "કાયમી", "Permanente", "Permanent", "Dauerhaft", "دائم", "永久の", "Flattening makes redactions permanent inside the PDF.", "General"),
        entry("password", "Noun", "A secret word or phrase used to verify authorized access.", "पासवर्ड / गुप्तशब्द", "पासवर्ड", "கடவுச்சொல்", "పాస్‌వర్డ్", "পাসওয়ার্ড", "પાસવર્ડ", "Contraseña", "Mot de passe", "Passwort", "كلمة المرور", "パスワード", "Use a strong password when locking sensitive files.", "Tech"),
        entry("memory", "Noun", "The faculty by which the mind stores and recalls information.", "स्मृति / याददाश्त", "स्मरणशक्ती", "நினைவகம்", "జ్ఞాపకశక్తి", "স্মৃতি", "યાદશક્તિ", "Memoria", "Mémoire", "Gedächtnis", "ذاكرة", "記憶", "Spaced intervals reinforce long-term memory.", "Science"),
        entry("psychology", "Noun", "The scientific study of the human mind and behavior.", "मनोविज्ञान", "मानसशास्त्र", "உளவியல்", "మనస్తత్వశాస్త్రం", "মনোবিজ্ঞান", "મનોવિજ્ઞાન", "Psicología", "Psychologie", "Psychologie", "علم النفس", "心理学", "Cognitive psychology explains why flashcards work.", "Science"),
        entry("demonstrate", "Verb", "To show clearly by evidence, reasoning, or example.", "प्रदर्शित करना / सिद्ध करना", "दाखवणे", "நிரூபி", "నిరూపించు", "প্রমাণ করা", "દર્શાવવું", "Demostrar", "Démontrer", "Zeigen", "يُظهر", "実証する", "Results demonstrate steady gains in comprehension.", "Academic"),
        entry("accelerate", "Verb", "To increase in speed, progress, or rate of development.", "तेज़ करना / गति बढ़ाना", "वेग वाढवणे", "வேகப்படுத்து", "వేగవంతం చేయి", "ত্বরান্বিত করা", "વેગ વધારવો", "Acelerar", "Accélérer", "Beschleunigen", "يسرّع", "加速する", "Smart quizzes accelerate exam preparation.", "General"),
        entry("consistency", "Noun", "Steadfast adherence to the same daily practice or standard.", "निरंतरता / संगति", "सातत्य", "நிலைத்தன்மை", "స్థిరత్వం", "ধারাবাহিকতা", "સાતત્ય", "Constancia", "Constance", "Beständigkeit", "الاستمرارية", "一貫性", "Consistency is the quiet engine of mastery.", "General"),
        entry("contract", "Noun", "A written or spoken agreement enforceable by law.", "अनुबंध / समझौता", "करार", "ஒப்பந்தம்", "ఒప్పందం", "চুক্তি", "કરાર", "Contrato", "Contrat", "Vertrag", "عقد", "契約", "Review every clause in the contract carefully.", "Legal"),
        entry("corporate", "Adjective", "Relating to a large business organization or company.", "कॉर्पोरेट / निगम संबंधी", "कंपनीविषयक", "நிறுவன", "కార్పొరేట్", "কর্পোরেট", "કોર્પોરેટ", "Corporativo", "D'entreprise", "Unternehmens-", "شركات", "企業の", "Corporate compliance reports require signed approvals.", "Business"),
        entry("evaluate", "Verb", "To assess or form an informed judgment about value or quality.", "मूल्यांकन करना", "मूल्यमापन करणे", "மதிப்பிடு", "మూల్యాంకనం చేయి", "মূল্যায়ন করা", "મૂલ્યાંકન કરવું", "Evaluar", "Évaluer", "Bewerten", "يقيّم", "評価する", "Evaluate key figures before making decisions.", "Business"),
        entry("structure", "Noun", "The arrangement and relationship between parts of something complex.", "संरचना / ढांचा", "रचना", "அமைப்பு", "నిర్మాణం", "গঠন", "માળખું", "Estructura", "Structure", "Struktur", "هيكل", "構造", "Clear structure makes lengthy reports easier to scan.", "General"),
        entry("flatten", "Verb", "To merge annotations and form layers permanently into a PDF page.", "समतल करना / लॉक करना", "एकीकृत करणे", "ஒன்றிணை", "విలీనం చేయి", "একীভূত করা", "એકત્ર કરવું", "Aplanar", "Aplatir", "Reduzieren", "تسطيح", "統合する", "Flatten the PDF before emailing a signed agreement.", "Office"),
        entry("merge", "Verb", "To combine two or more files into a single unified document.", "मिलाना / संयोजित करना", "एकत्र करणे", "ஒன்றிணை", "కలుపు", "একত্রিত করা", "જોડવું", "Combinar", "Fusionner", "Zusammenführen", "دمج", "結合する", "Merge chapter PDFs into one study handbook.", "Office"),
        entry("compress", "Verb", "To reduce file size while keeping content legible.", "संपीड़ित करना / छोटा करना", "आकार कमी करणे", "சுருக்கு", "కుదించు", "সংকুচিত করা", "સંકુચિત કરવું", "Comprimir", "Compresser", "Komprimieren", "ضغط", "圧縮する", "Compress large scans before uploading or sharing.", "Tech"),
        entry("theme", "Noun", "A visual color palette or central subject of a work.", "थीम / विषय", "थीम", "கருப்பொருள்", "థీమ్", "থিম", "થીમ", "Tema", "Thème", "Thema", "سمة", "テーマ", "Switch to sepia theme for relaxed evening reading.", "General"),
        entry("session", "Noun", "A dedicated period devoted to a particular activity or study.", "सत्र", "सत्र", "அமர்வு", "సెషన్", "সেশন", "સત્ર", "Sesión", "Session", "Sitzung", "جلسة", "セッション", "Complete one short study session every morning.", "General"),
        entry("word", "Noun", "A single distinct meaningful element of speech or writing.", "शब्द", "शब्द", "சொல்", "పదం", "শব্দ", "શબ્દ", "Palabra", "Mot", "Wort", "كلمة", "単語", "Tap any word to reveal its meaning and auto-save it.", "General"),
        entry("meaning", "Noun", "What is intended to be expressed by a word, text, or concept.", "अर्थ / मतलब", "अर्थ", "பொருள்", "అర్థం", "অর্থ", "અર્થ", "Significado", "Sens", "Bedeutung", "معنى", "意味", "Instant meaning lookup keeps your reading flow unbroken.", "General"),
        entry("page", "Noun", "One side of a sheet of paper or digital leaf in a document.", "पृष्ठ / पेज", "पान", "பக்கம்", "పేజీ", "পৃষ্ঠা", "પાનું", "Página", "Page", "Seite", "صفحة", "ページ", "Jump directly to any page from the table of contents.", "General"),
        entry("study", "Noun", "Devotion of time and attention to acquiring knowledge.", "अध्ययन / पढ़ाई", "अभ्यास", "படிப்பு", "అధ్యయనం", "অধ্যয়ন", "અભ્યાસ", "Estudio", "Étude", "Studium", "دراسة", "学習", "Organize study PDFs into topic folders.", "Academic")
    )

    private val mapByWord: Map<String, DictionaryEntry> = entriesList.associateBy { it.word.lowercase() }

    private fun entry(
        word: String,
        pos: String,
        en: String,
        hi: String,
        mr: String,
        ta: String,
        te: String,
        bn: String,
        gu: String,
        es: String,
        fr: String,
        de: String,
        ar: String,
        ja: String,
        example: String,
        topic: String
    ) = DictionaryEntry(
        word = word.replaceFirstChar { it.uppercase() },
        partOfSpeech = pos,
        englishMeaning = en,
        translations = mapOf(
            "en" to en,
            "hi" to hi,
            "mr" to mr,
            "ta" to ta,
            "te" to te,
            "bn" to bn,
            "gu" to gu,
            "es" to es,
            "fr" to fr,
            "de" to de,
            "ar" to ar,
            "ja" to ja
        ),
        exampleSentence = example,
        topicTag = topic
    )

    fun allStarterWords(): List<DictionaryEntry> = entriesList

    fun lookup(rawWord: String): DictionaryEntry? {
        val cleaned = rawWord.trim().lowercase().replace(Regex("[^a-z]"), "")
        if (cleaned.length < 2) return null
        mapByWord[cleaned]?.let { return it }

        // Morphological stemming fallback for plurals, participles, and adverbs
        val candidates = listOf(
            cleaned.removeSuffix("s"),
            cleaned.removeSuffix("es"),
            cleaned.removeSuffix("ed"),
            cleaned.removeSuffix("d"),
            cleaned.removeSuffix("ing"),
            cleaned.removeSuffix("ing") + "e",
            cleaned.removeSuffix("ly"),
            cleaned.removeSuffix("ies") + "y"
        )
        for (c in candidates) {
            if (c.length >= 3) {
                mapByWord[c]?.let { return it }
            }
        }
        // Prefix match for closely related roots
        return entriesList.firstOrNull {
            it.word.lowercase().startsWith(cleaned.take(6)) && cleaned.length >= 5
        }
    }
}
