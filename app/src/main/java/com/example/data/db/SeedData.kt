package com.example.data.db

import com.example.data.model.ClassChatMessageEntity
import com.example.data.model.DifficultyLevel
import com.example.data.model.ExamAttemptEntity
import com.example.data.model.LiveClassEntity
import com.example.data.model.ManagedUserEntity
import com.example.data.model.NoteCategory
import com.example.data.model.QuestionEntity
import com.example.data.model.QuestionType
import com.example.data.model.SamplePaperEntity
import com.example.data.model.ScheduleItem
import com.example.data.model.StudentProfileEntity
import com.example.data.model.StudyNoteEntity
import com.example.data.model.VideoLectureEntity

object SeedData {

    val initialProfile = StudentProfileEntity(
        id = 1,
        name = "Aarav Sharma",
        email = "aarav.sharma@edulift.local",
        gradeClass = 10,
        board = "CBSE",
        dailyGoalMinutes = 120,
        studiedMinutesToday = 78,
        totalStudyHours = 142.5f,
        streakDays = 12,
        completedChapters = 28,
        totalChapters = 45,
        xpPoints = 2840,
        weeklyChallengeDone = 4,
        weeklyChallengeTarget = 5
    )

    val todaySchedule = listOf(
        ScheduleItem("07:30 AM", "Quadratic Equations Drill", "Mathematics", "45m", true),
        ScheduleItem("04:00 PM", "Light: Refraction Live Lab", "Physics", "60m", false),
        ScheduleItem("06:15 PM", "Carbon & Compounds PYQs", "Chemistry", "40m", false),
        ScheduleItem("08:30 PM", "Revision Notes: Nationalism", "Social Science", "30m", false)
    )

    val questions = listOf(
        QuestionEntity(
            prompt = "If the roots of the quadratic equation kx² + 2x + 3 = 0 are real and equal, what is the value of k?",
            questionType = QuestionType.MCQ.name,
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "1/3|2/3|3/2|3",
            correctAnswer = "1/3",
            explanation = "For equal real roots, discriminant D = b² - 4ac = 0. Here a = k, b = 2, c = 3. So 4 - 12k = 0 ⇒ k = 4/12 = 1/3.",
            hint = "Set the discriminant b² - 4ac equal to zero.",
            marks = 1,
            yearTag = "2024",
            isPyq = true,
            isRepeated = true,
            isBookmarked = true,
            attemptedCount = 3,
            correctCount = 2
        ),
        QuestionEntity(
            prompt = "Which of the following statements are TRUE about convex mirrors? (Select all that apply)",
            questionType = QuestionType.MSQ.name,
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "Always forms virtual image|Wider field of view|Image is always enlarged|Used as rear-view mirrors",
            correctAnswer = "Always forms virtual image|Wider field of view|Used as rear-view mirrors",
            explanation = "A convex mirror always produces a virtual, erect, and diminished image regardless of object distance, giving drivers a wider field of view.",
            hint = "Think about side-view mirrors on vehicles — are cars seen bigger or smaller?",
            marks = 2,
            yearTag = "2025",
            isPyq = true,
            attemptedCount = 2,
            correctCount = 1,
            lastWrong = true
        ),
        QuestionEntity(
            prompt = "The functional group present in ethanol (C₂H₅OH) is the aldehyde group (-CHO).",
            questionType = QuestionType.TRUE_FALSE.name,
            subject = "Chemistry",
            chapter = "Carbon & Its Compounds",
            gradeClass = 10,
            board = "ICSE",
            difficulty = DifficultyLevel.EASY.name,
            optionsCsv = "True|False",
            correctAnswer = "False",
            explanation = "Ethanol contains the hydroxyl (-OH) functional group, which defines alcohols. Aldehydes contain -CHO.",
            hint = "Look at the suffix '-ol' in ethanol.",
            marks = 1,
            yearTag = "2023",
            isPyq = true,
            attemptedCount = 4,
            correctCount = 4
        ),
        QuestionEntity(
            prompt = "The SI unit of electric potential difference is ________.",
            questionType = QuestionType.FILL_BLANK.name,
            subject = "Physics",
            chapter = "Electricity",
            gradeClass = 10,
            board = "State Board",
            difficulty = DifficultyLevel.EASY.name,
            optionsCsv = "",
            correctAnswer = "Volt",
            explanation = "Potential difference V = W/Q = 1 Joule / 1 Coulomb = 1 Volt (V), named after Alessandro Volta.",
            hint = "Named after the Italian physicist who invented the electric battery.",
            marks = 1,
            attemptedCount = 2,
            correctCount = 2
        ),
        QuestionEntity(
            prompt = "State Ohm's Law mathematically and define 'R'.",
            questionType = QuestionType.VERY_SHORT.name,
            subject = "Physics",
            chapter = "Electricity",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.EASY.name,
            optionsCsv = "",
            correctAnswer = "V = IR; R is resistance (ratio of voltage to current at constant temperature).",
            explanation = "At constant temperature, current (I) flowing through a metallic conductor is directly proportional to potential difference (V): V ∝ I ⇒ V = IR, where R is electrical resistance measured in Ohms (Ω).",
            hint = "Connect V, I, and R in a single equation.",
            marks = 1,
            yearTag = "2022",
            isPyq = true,
            isRepeated = true,
            attemptedCount = 1,
            correctCount = 1
        ),
        QuestionEntity(
            prompt = "Why do ionic compounds have high melting and boiling points?",
            questionType = QuestionType.SHORT.name,
            subject = "Chemistry",
            chapter = "Metals & Non-Metals",
            gradeClass = 10,
            board = "ICSE",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "",
            correctAnswer = "Strong electrostatic forces of attraction between oppositely charged ions require large heat energy to overcome.",
            explanation = "In a crystal lattice, cations and anions are bound by powerful electrostatic forces. Breaking these ionic bonds demands significant thermal energy, leading to high melting and boiling points.",
            hint = "Mention the nature of the force holding positive and negative ions together.",
            marks = 2,
            yearTag = "2024",
            isPyq = true,
            isRepeated = true,
            isBookmarked = true
        ),
        QuestionEntity(
            prompt = "Explain the double circulation of blood in humans and why it is necessary for warm-blooded animals.",
            questionType = QuestionType.LONG.name,
            subject = "Biology",
            chapter = "Life Processes",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.HARD.name,
            optionsCsv = "",
            correctAnswer = "Blood passes through the heart twice per cycle: pulmonary (heart-lungs-heart) and systemic (heart-body-heart), preventing mixing of oxygenated and deoxygenated blood.",
            explanation = "Double circulation consists of (1) Pulmonary circulation: deoxygenated blood goes from right ventricle to lungs for oxygenation and returns to left atrium. (2) Systemic circulation: oxygenated blood is pumped from left ventricle to the entire body. Complete separation ensures high energy supply needed by warm-blooded mammals & birds to regulate body temperature.",
            hint = "Divide your answer into Pulmonary circuit, Systemic circuit, and Energy advantage.",
            marks = 5,
            yearTag = "2023",
            isPyq = true,
            isRepeated = true
        ),
        QuestionEntity(
            prompt = "Case Study: A student places a 2 cm tall object 15 cm in front of a concave mirror of focal length 10 cm. Where is the image formed?",
            questionType = QuestionType.CASE_BASED.name,
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.HARD.name,
            optionsCsv = "-30 cm (Real & Inverted)|+30 cm (Virtual & Erect)|-15 cm (Same size)|-6 cm (Diminished)",
            correctAnswer = "-30 cm (Real & Inverted)",
            explanation = "Using mirror formula 1/f = 1/v + 1/u with u = -15 cm and f = -10 cm: 1/v = -1/10 - (-1/15) = (-3 + 2)/30 = -1/30 ⇒ v = -30 cm. Negative sign indicates a real, inverted image on the same side.",
            hint = "Use Cartesian sign convention: u = -15 cm, f = -10 cm in 1/f = 1/v + 1/u.",
            marks = 4,
            yearTag = "2025",
            isPyq = true,
            attemptedCount = 2,
            correctCount = 0,
            lastWrong = true
        ),
        QuestionEntity(
            prompt = "Assertion (A): Silver chloride turns grey in sunlight.\nReason (R): Decomposition of silver chloride into silver and chlorine occurs in the presence of sunlight.",
            questionType = QuestionType.ASSERTION_REASON.name,
            subject = "Chemistry",
            chapter = "Chemical Reactions",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "Both A and R are true, and R is correct explanation|Both A and R are true, but R is not explanation|A is true but R is false|A is false but R is true",
            correctAnswer = "Both A and R are true, and R is correct explanation",
            explanation = "Photolytic decomposition: 2AgCl(s) → 2Ag(s) + Cl₂(g) under sunlight. The metallic silver formed appears grey, directly explaining Assertion A.",
            hint = "Recall photolytic decomposition used in black-and-white photography.",
            marks = 1,
            yearTag = "2024",
            isPyq = true,
            isRepeated = true,
            attemptedCount = 2,
            correctCount = 2
        ),
        QuestionEntity(
            prompt = "Competency Check: Riya observes that the pH of soil in her garden is 5.2, causing stunted plant growth. Which substance should she add to neutralize excess acidity?",
            questionType = QuestionType.COMPETENCY.name,
            subject = "Chemistry",
            chapter = "Acids, Bases & Salts",
            gradeClass = 10,
            board = "State Board",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "Quick lime (CaO) or slaked lime|Dilute hydrochloric acid|Vinegar (acetic acid)|Common salt (NaCl)",
            correctAnswer = "Quick lime (CaO) or slaked lime",
            explanation = "A pH of 5.2 is acidic. Farmers and gardeners add basic compounds like quick lime (CaO), slaked lime (Ca(OH)₂), or chalk (CaCO₃) to bring soil pH closer to neutral (6.5–7.2).",
            hint = "Acidic soil needs a gentle base to neutralize it.",
            marks = 1,
            attemptedCount = 1,
            correctCount = 1
        ),
        QuestionEntity(
            prompt = "What is the value of sin²60° + cos²60° + tan²45°?",
            questionType = QuestionType.MCQ.name,
            subject = "Mathematics",
            chapter = "Trigonometry",
            gradeClass = 10,
            board = "CBSE",
            difficulty = DifficultyLevel.EASY.name,
            optionsCsv = "2|1|3|3/2",
            correctAnswer = "2",
            explanation = "By Pythagorean identity, sin²θ + cos²θ = 1. Also tan 45° = 1, so tan²45° = 1. Total = 1 + 1 = 2.",
            hint = "Apply sin²θ + cos²θ = 1 first!",
            marks = 1,
            yearTag = "2022",
            isPyq = true,
            attemptedCount = 5,
            correctCount = 4
        ),
        QuestionEntity(
            prompt = "For Class 12 Physics: What happens to the fringe width in Young's Double Slit Experiment if the distance between the slits is doubled?",
            questionType = QuestionType.MCQ.name,
            subject = "Physics",
            chapter = "Wave Optics",
            gradeClass = 12,
            board = "CBSE",
            difficulty = DifficultyLevel.HARD.name,
            optionsCsv = "Halved|Doubled|Remains same|Becomes four times",
            correctAnswer = "Halved",
            explanation = "Fringe width β = λD / d. Since β is inversely proportional to slit separation d, doubling d halves the fringe width.",
            hint = "Check whether 'd' is in the numerator or denominator of β = λD/d.",
            marks = 1,
            yearTag = "2025",
            isPyq = true
        ),
        QuestionEntity(
            prompt = "For Class 6 Science: Which component of food helps primarily in body building and tissue repair?",
            questionType = QuestionType.MCQ.name,
            subject = "Biology",
            chapter = "Components of Food",
            gradeClass = 6,
            board = "CBSE",
            difficulty = DifficultyLevel.EASY.name,
            optionsCsv = "Proteins|Carbohydrates|Fats|Roughage",
            correctAnswer = "Proteins",
            explanation = "Proteins are known as body-building foods because they build muscles, enzymes, and repair damaged cells.",
            hint = "Carbs give instant energy; what builds muscle?",
            marks = 1
        ),
        QuestionEntity(
            prompt = "In a right triangle ABC right-angled at B, if tan A = 1, verify 2 sin A cos A = 1.",
            questionType = QuestionType.SHORT.name,
            subject = "Mathematics",
            chapter = "Trigonometry",
            gradeClass = 10,
            board = "ICSE",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "",
            correctAnswer = "tan A = 1 ⇒ A = 45°; 2·(1/√2)·(1/√2) = 2/2 = 1.",
            explanation = "Since tan A = 1, ∠A = 45°. Substituting sin 45° = 1/√2 and cos 45° = 1/√2 gives 2 × (1/2) = 1.",
            hint = "Find angle A where opposite equals adjacent.",
            marks = 2,
            isBookmarked = true
        ),
        QuestionEntity(
            prompt = "A train accelerates uniformly from rest to 72 km/h in 20 s. Find its acceleration in m/s².",
            questionType = QuestionType.MCQ.name,
            subject = "Physics",
            chapter = "Motion",
            gradeClass = 9,
            board = "State Board",
            difficulty = DifficultyLevel.MEDIUM.name,
            optionsCsv = "1 m/s²|3.6 m/s²|2 m/s²|0.5 m/s²",
            correctAnswer = "1 m/s²",
            explanation = "Convert 72 km/h to m/s: 72 × (5/18) = 20 m/s. Acceleration a = (v - u)/t = (20 - 0)/20 = 1 m/s².",
            hint = "Multiply km/h by 5/18 to convert into m/s.",
            marks = 1,
            attemptedCount = 3,
            correctCount = 1,
            lastWrong = true
        )
    )

    val samplePapers = listOf(
        SamplePaperEntity(
            title = "CBSE Class 10 Science Board Paper 2025",
            board = "CBSE",
            gradeClass = 10,
            subject = "Science",
            year = 2025,
            durationMinutes = 180,
            totalMarks = 80,
            patternLabel = "5 Sections • Competency 50%",
            markingScheme = "Sec A: 20×1M MCQ/A&R • Sec B: 6×2M VSA • Sec C: 7×3M SA • Sec D: 3×5M LA • Sec E: 3×4M Case",
            answerKeySummary = "Q1: C | Q2: B | Q3: A | Q4: D | Q5: C | Full step-by-step step-marking rubric included.",
            isPyqPaper = true
        ),
        SamplePaperEntity(
            title = "CBSE Class 10 Maths Standard PYQ 2024",
            board = "CBSE",
            gradeClass = 10,
            subject = "Mathematics",
            year = 2024,
            durationMinutes = 180,
            totalMarks = 80,
            patternLabel = "Latest Board Blueprint",
            markingScheme = "Step-marking: Formula 0.5M, Substitution 1M, Final simplified answer with unit 0.5M.",
            answerKeySummary = "Includes Trigonometry, Quadratics, Triangles, and Statistics verified solutions.",
            isPyqPaper = true,
            isDownloaded = true
        ),
        SamplePaperEntity(
            title = "ICSE Class 10 Physics Specimen Paper",
            board = "ICSE",
            gradeClass = 10,
            subject = "Physics",
            year = 2025,
            durationMinutes = 120,
            totalMarks = 80,
            patternLabel = "Sec A Compulsory + Sec B (4/6)",
            markingScheme = "Numerical marks awarded only with SI units. Ray diagrams require arrow directions.",
            answerKeySummary = "Covers Force, Work-Energy, Refraction, Sound, Electricity & Household Circuits.",
            isPyqPaper = false
        ),
        SamplePaperEntity(
            title = "State Board Class 12 Physics Mock Paper",
            board = "State Board",
            gradeClass = 12,
            subject = "Physics",
            year = 2025,
            durationMinutes = 180,
            totalMarks = 70,
            patternLabel = "Full-Length Mock Test",
            markingScheme = "Part A: 18 Obj • Part B: 7 Short • Part C: 5 Medium • Part D: 3 Derivations.",
            answerKeySummary = "Covers Electrostatics, Magnetism, Ray & Wave Optics, Dual Nature & Semiconductors.",
            isPyqPaper = false
        ),
        SamplePaperEntity(
            title = "CBSE Class 10 Chemistry Rapid PYQ Set",
            board = "CBSE",
            gradeClass = 10,
            subject = "Chemistry",
            year = 2023,
            durationMinutes = 60,
            totalMarks = 40,
            patternLabel = "Chapter-wise Repeated PYQs",
            markingScheme = "Balanced chemical equation carries 1 full mark. State symbols earn +0.5 precision.",
            answerKeySummary = "Top 25 most repeated reactions, pH cases, and carbon isomerism questions.",
            isPyqPaper = true
        )
    )

    val examAttempts = listOf(
        ExamAttemptEntity(
            paperTitle = "Quadratics & Trig Mini Mock",
            subject = "Mathematics",
            totalQuestions = 10,
            attempted = 10,
            correct = 8,
            wrong = 2,
            markedForReview = 1,
            scorePercent = 80,
            timeTakenSeconds = 1140,
            timestamp = System.currentTimeMillis() - 86_400_000L * 5,
            mode = "Smart Timer"
        ),
        ExamAttemptEntity(
            paperTitle = "Electricity Formula Sprint",
            subject = "Physics",
            totalQuestions = 8,
            attempted = 8,
            correct = 5,
            wrong = 3,
            markedForReview = 2,
            scorePercent = 63,
            timeTakenSeconds = 980,
            timestamp = System.currentTimeMillis() - 86_400_000L * 3,
            mode = "Mock Test"
        ),
        ExamAttemptEntity(
            paperTitle = "Carbon & Metals PYQ Test",
            subject = "Chemistry",
            totalQuestions = 12,
            attempted = 11,
            correct = 10,
            wrong = 1,
            markedForReview = 0,
            scorePercent = 83,
            timeTakenSeconds = 1420,
            timestamp = System.currentTimeMillis() - 86_400_000L * 1,
            mode = "PYQ Test"
        )
    )

    val liveClasses = listOf(
        LiveClassEntity(
            title = "Light: Ray Diagrams & Mirror Formula Masterclass",
            teacherName = "Dr. Meera Iyer",
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            scheduleTime = "LIVE NOW • 4:00 PM",
            status = "LIVE",
            attendees = 342,
            notesSummary = "Sign conventions, concave vs convex ray rules, magnification shortcuts & 5 board numericals.",
            isAttended = true
        ),
        LiveClassEntity(
            title = "Quadratic Equations Word Problems Sprint",
            teacherName = "Prof. Rajesh Verma",
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            scheduleTime = "Today • 6:30 PM",
            status = "UPCOMING",
            attendees = 215,
            notesSummary = "Speed-distance, work-time & age problems solved with discriminant checks.",
            isReminderSet = true
        ),
        LiveClassEntity(
            title = "Organic Nomenclature & Homologous Series",
            teacherName = "Ananya Kulkarni",
            subject = "Chemistry",
            chapter = "Carbon & Its Compounds",
            gradeClass = 10,
            scheduleTime = "Tomorrow • 5:00 PM",
            status = "UPCOMING",
            attendees = 189,
            notesSummary = "IUPAC naming flowcharts, isomers of butane/pentane, esterification reaction."
        ),
        LiveClassEntity(
            title = "Trigonometric Identities in 40 Minutes",
            teacherName = "Prof. Rajesh Verma",
            subject = "Mathematics",
            chapter = "Trigonometry",
            gradeClass = 10,
            scheduleTime = "Recorded • 42m",
            status = "RECORDED",
            attendees = 1280,
            notesSummary = "Complete proof tricks for sin²+cos²=1, sec²-tan²=1, and board 3-mark proofs.",
            isAttended = true,
            isNotesDownloaded = true
        )
    )

    val chatMessages = listOf(
        ClassChatMessageEntity(
            classId = 1,
            senderName = "Dr. Meera Iyer",
            senderRole = "TEACHER",
            message = "Welcome everyone! Sharing the ray-diagram whiteboard now. Keep your sign convention table handy.",
            timestamp = System.currentTimeMillis() - 600_000L
        ),
        ClassChatMessageEntity(
            classId = 1,
            senderName = "Rohan Gupta",
            senderRole = "STUDENT",
            message = "Ma'am, is focal length always negative for a concave mirror?",
            isDoubt = true,
            isAnswered = true,
            answerText = "Yes! In Cartesian sign convention, the principal focus lies in front of the concave mirror (left of pole), so f < 0.",
            timestamp = System.currentTimeMillis() - 420_000L
        ),
        ClassChatMessageEntity(
            classId = 1,
            senderName = "Priya Nair",
            senderRole = "STUDENT",
            message = "How do we identify whether the image is virtual just from magnification value?",
            isDoubt = true,
            isAnswered = false,
            timestamp = System.currentTimeMillis() - 180_000L
        )
    )

    val videoLectures = listOf(
        VideoLectureEntity(
            title = "Quadratic Equations Complete Chapter",
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            durationLabel = "52:10",
            isShortRevision = false,
            teacherName = "Prof. Rajesh Verma",
            progressPercent = 72,
            keyTakeaways = "Factorization • Quadratic Formula • Discriminant D = b²-4ac • Nature of Roots"
        ),
        VideoLectureEntity(
            title = "Mirror Formula in 7 Minutes",
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            durationLabel = "07:15",
            isShortRevision = true,
            teacherName = "Dr. Meera Iyer",
            progressPercent = 100,
            keyTakeaways = "1/f = 1/v + 1/u • m = -v/u • Quick sign chart for exams",
            isNotesDownloaded = true
        ),
        VideoLectureEntity(
            title = "Ohm's Law & Series-Parallel Circuits",
            subject = "Physics",
            chapter = "Electricity",
            gradeClass = 10,
            durationLabel = "34:40",
            isShortRevision = false,
            teacherName = "Dr. Meera Iyer",
            progressPercent = 40,
            keyTakeaways = "V = IR • Equivalent resistance • Power P = VI = I²R = V²/R"
        ),
        VideoLectureEntity(
            title = "Carbon Versatile Nature Rapid Recap",
            subject = "Chemistry",
            chapter = "Carbon & Its Compounds",
            gradeClass = 10,
            durationLabel = "09:50",
            isShortRevision = true,
            teacherName = "Ananya Kulkarni",
            progressPercent = 20,
            keyTakeaways = "Catenation • Tetravalency • Covalent Bonding • Allotropes"
        ),
        VideoLectureEntity(
            title = "Human Heart Double Circulation",
            subject = "Biology",
            chapter = "Life Processes",
            gradeClass = 10,
            durationLabel = "28:25",
            isShortRevision = false,
            teacherName = "Dr. Kavita Rao",
            progressPercent = 85,
            keyTakeaways = "Four chambers • Valves • Pulmonary vs Systemic pathway"
        )
    )

    val studyNotes = listOf(
        StudyNoteEntity(
            title = "Quadratic Equations Formula Sheet",
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            noteType = NoteCategory.FORMULA.name,
            summary = "Standard form, roots formula, discriminant cases & sum/product shortcuts.",
            contentBody = "• Standard Form: ax² + bx + c = 0 (a ≠ 0)\n• Quadratic Formula: x = (-b ± √(b² - 4ac)) / 2a\n• Discriminant D = b² - 4ac\n  - D > 0: Two distinct real roots\n  - D = 0: Two equal real roots (-b/2a)\n  - D < 0: No real roots\n• Sum of roots = -b/a  |  Product of roots = c/a",
            isBookmarked = true,
            isDownloaded = true
        ),
        StudyNoteEntity(
            title = "Light & Optics Mind Map",
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            noteType = NoteCategory.MINDMAP.name,
            summary = "Visual branching of Reflection, Spherical Mirrors, Refraction, Snell's Law & Lenses.",
            contentBody = "LIGHT OPTICS\n ├── Reflection → Laws: ∠i = ∠r\n │    ├── Concave Mirror (f < 0): Shaving, Headlights\n │    └── Convex Mirror (f > 0): Rear-view, Security\n └── Refraction → Snell's Law: n = sin i / sin r\n      ├── Convex Lens (P > 0): Converging\n      └── Concave Lens (P < 0): Diverging\n      Power P (Dioptre) = 1 / f(m)",
            isBookmarked = true
        ),
        StudyNoteEntity(
            title = "Electricity Handwritten Revision",
            subject = "Physics",
            chapter = "Electricity",
            gradeClass = 10,
            noteType = NoteCategory.HANDWRITTEN.name,
            summary = "Topper-style crisp margin notes with boxed units and Joule heating trick.",
            contentBody = "★ Charge: Q = n·e  (e = 1.6×10⁻¹⁹ C)\n★ Current: I = Q/t  [Ampere]\n★ Voltage: V = W/Q  [Volt]\n★ Ohm's Law: V = IR  [R in Ohm Ω]\n★ Series: Rs = R₁ + R₂ + R₃ (Current same)\n★ Parallel: 1/Rp = 1/R₁ + 1/R₂ (Voltage same)\n★ Joule's Heating: H = I²Rt  [Remember: Iron, Toaster, Bulb!]",
            isDownloaded = true
        ),
        StudyNoteEntity(
            title = "Acids, Bases & Salts Definitions",
            subject = "Chemistry",
            chapter = "Acids, Bases & Salts",
            gradeClass = 10,
            noteType = NoteCategory.DEFINITION.name,
            summary = "Must-write board keywords for indicators, pH scale, Bleaching Powder & Plaster of Paris.",
            contentBody = "• Indicator: Substance that changes colour/odour in acidic or basic medium.\n• pH Scale: Measures H⁺ ion concentration (0 acidic, 7 neutral, 14 basic).\n• Neutralization: Acid + Base → Salt + Water.\n• Bleaching Powder: CaOCl₂ (used for disinfecting drinking water).\n• Plaster of Paris: CaSO₄·½H₂O (sets into gypsum with water).",
            isBookmarked = false
        ),
        StudyNoteEntity(
            title = "Trigonometry Quick Short Notes",
            subject = "Mathematics",
            chapter = "Trigonometry",
            gradeClass = 10,
            noteType = NoteCategory.SHORT.name,
            summary = "One-page table of ratios, standard angles & identities for last-minute revision.",
            contentBody = "Ratios: sin=P/H, cos=B/H, tan=P/B\nIdentities:\n1. sin²θ + cos²θ = 1\n2. 1 + tan²θ = sec²θ\n3. 1 + cot²θ = cosec²θ\nTip: Always convert sec, cosec, tan, cot into sin & cos first during proofs!"
        ),
        StudyNoteEntity(
            title = "Life Processes Detailed Board PDF",
            subject = "Biology",
            chapter = "Life Processes",
            gradeClass = 10,
            noteType = NoteCategory.DETAILED.name,
            summary = "Complete notes on Nutrition, Respiration, Transportation, and Excretion in humans & plants.",
            contentBody = "1. Autotrophic Nutrition: 6CO₂ + 12H₂O → C₆H₁₂O₆ + 6O₂ + 6H₂O (Sunlight, Chlorophyll).\n2. Aerobic Respiration: Yields 38 ATP in mitochondria.\n3. Transportation: Xylem moves water (unidirectional); Phloem translocates food (bidirectional).\n4. Excretion: Nephron performs ultrafiltration, selective reabsorption & tubular secretion."
        ),
        StudyNoteEntity(
            title = "NCERT Class 10 Maths Ch. 4 Solutions",
            subject = "Mathematics",
            chapter = "Quadratic Equations",
            gradeClass = 10,
            noteType = NoteCategory.NCERT.name,
            summary = "Step-by-step NCERT exercise solutions for Factorization, Quadratic Formula & Nature of Roots.",
            contentBody = "Ex 4.1 Q1: Check if (x+1)² = 2(x-3) is quadratic → x² + 7 = 0 (Yes, degree 2).\nEx 4.2 Q1: x² - 3x - 10 = 0 → (x-5)(x+2) = 0 ⇒ x = 5, -2.\nEx 4.3 Q1: Equal roots when D = b² - 4ac = 0."
        ),
        StudyNoteEntity(
            title = "NCERT Class 10 Science Ch. 10 Solutions",
            subject = "Physics",
            chapter = "Light - Reflection & Refraction",
            gradeClass = 10,
            noteType = NoteCategory.NCERT.name,
            summary = "Verified textbook in-text and back-exercise numericals with Cartesian sign convention.",
            contentBody = "In-text Q1: Principal focus of a concave mirror is the point where rays parallel to principal axis meet after reflection.\nEx Q10: Object 5 cm at 25 cm before convex lens (f=10 cm) → 1/v = 1/10 - 1/25 = 3/50 ⇒ v = +16.7 cm, inverted."
        ),
        StudyNoteEntity(
            title = "Board Exam Last-Day Revision PDF",
            subject = "Chemistry",
            chapter = "Chemical Reactions",
            gradeClass = 10,
            noteType = NoteCategory.REVISION.name,
            summary = "High-yield balanced equations, colour changes, gas tests & precipitates on one rapid revision sheet.",
            contentBody = "• 2Pb(NO₃)₂ → 2PbO(yellow) + 4NO₂(brown fumes) + O₂\n• Fe + CuSO₄(blue) → FeSO₄(pale green) + Cu(brown)\n• Ca(OH)₂ + CO₂ → CaCO₃(white ppt) + H₂O\n• H₂ gas test: burns with a pop sound."
        )
    )

    val managedUsers = listOf(
        ManagedUserEntity(name = "Aarav Sharma", role = "STUDENT", gradeOrDept = "Class 10", board = "CBSE", accuracyPercent = 82, xpPoints = 2840),
        ManagedUserEntity(name = "Diya Patel", role = "STUDENT", gradeOrDept = "Class 10", board = "ICSE", accuracyPercent = 91, xpPoints = 3490),
        ManagedUserEntity(name = "Kabir Mehta", role = "STUDENT", gradeOrDept = "Class 12", board = "CBSE", accuracyPercent = 87, xpPoints = 3180),
        ManagedUserEntity(name = "Sneha Verma", role = "STUDENT", gradeOrDept = "Class 9", board = "State Board", accuracyPercent = 76, xpPoints = 2210),
        ManagedUserEntity(name = "Dr. Meera Iyer", role = "TEACHER", gradeOrDept = "Physics", board = "CBSE & ICSE", accuracyPercent = 98, xpPoints = 5400),
        ManagedUserEntity(name = "Prof. Rajesh Verma", role = "TEACHER", gradeOrDept = "Mathematics", board = "All Boards", accuracyPercent = 99, xpPoints = 6100)
    )
}
