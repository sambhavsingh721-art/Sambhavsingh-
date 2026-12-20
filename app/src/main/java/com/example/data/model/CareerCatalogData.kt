package com.example.data.model

object CareerCatalogData {

    val streamGuides: Map<CareerStream, String> = mapOf(
        CareerStream.SCIENCE_PCM to "Best for students who enjoy Physics, Mathematics, logical problem-solving, coding, engineering, aviation, or architecture. Keeps doors open to Engineering, CS/AI, Defence, Finance, and Management.",
        CareerStream.SCIENCE_PCB to "Ideal for students passionate about Biology, human health, research, genetics, and life sciences. Leads to Medicine (MBBS/BDS), Biotechnology, Pharmacy, Psychology, and Environmental Science.",
        CareerStream.COMMERCE to "Great fit for analytical thinkers drawn to business, economics, markets, accounting, law, and entrepreneurship. Pairs well with Mathematics for CA, Actuarial Science, FinTech, and top management degrees.",
        CareerStream.ARTS to "Perfect for curious communicators, creators, and future leaders interested in law, civil services, journalism, design, psychology, history, international relations, and public policy."
    )

    val options: List<CareerOption> = listOf(
        CareerOption(
            id = "software_ai_eng",
            title = "Software & AI Engineer",
            stream = CareerStream.SCIENCE_PCM,
            summary = "Build mobile apps, cloud platforms, machine learning systems, and cybersecurity tools.",
            requiredQualification = "Class 12 with Physics, Chemistry & Mathematics (PCM) + B.Tech / B.E. / B.Sc CS",
            degreeCourses = listOf("B.Tech Computer Science", "B.Tech AI & Data Science", "BCA + MCA", "B.Sc CS (Hons)"),
            entranceExams = listOf("JEE Main", "JEE Advanced", "BITSAT", "CUET UG", "State CETs"),
            topColleges = listOf("IIT Bombay / Delhi / Madras", "NIT Trichy / Surathkal", "IIIT Hyderabad", "BITS Pilani"),
            roadmapSteps = listOf(
                "Class 9–10: Build strong Maths, Algebra & basic Python/logic habits.",
                "Class 11–12: Choose PCM (+ CS if offered) & prepare JEE concepts.",
                "Year 1–2 College: Master DSA, Android/Web dev & Git projects.",
                "Year 3–4 College: Internships, open-source contributions & placements."
            ),
            salaryRangeHint = "₹6–25+ LPA (entry to mid-level varies by skill)"
        ),
        CareerOption(
            id = "aerospace_mech",
            title = "Aerospace & Robotics Engineer",
            stream = CareerStream.SCIENCE_PCM,
            summary = "Design spacecraft, satellites, EVs, drones, and industrial automation systems.",
            requiredQualification = "Class 12 PCM (75%+ for IIT/NIT eligibility) + B.Tech Aerospace/Mechanical",
            degreeCourses = listOf("B.Tech Aerospace", "B.Tech Mechanical", "B.Tech Mechatronics"),
            entranceExams = listOf("JEE Main", "JEE Advanced", "GATE (PG)"),
            topColleges = listOf("IIST Thiruvananthapuram", "IIT Kanpur / Bombay", "NIT Warangal", "VIT Vellore"),
            roadmapSteps = listOf(
                "Class 9–10: Focus on Motion, Force, Trigonometry & science projects.",
                "Class 11–12: Master Mechanics, Calculus & Rotational Physics.",
                "College: Join robotics/rocket clubs, CAD design & ISRO/DRDO internships."
            ),
            salaryRangeHint = "₹5–18+ LPA"
        ),
        CareerOption(
            id = "architect_design",
            title = "Architect & Urban Designer",
            stream = CareerStream.SCIENCE_PCM,
            summary = "Plan sustainable buildings, smart cities, interior spaces, and public infrastructure.",
            requiredQualification = "Class 12 with Maths (PCM) + 5-year B.Arch degree",
            degreeCourses = listOf("B.Arch (5 Years)", "B.Plan Urban Planning", "B.Des Product Design"),
            entranceExams = listOf("NATA", "JEE Main Paper 2", "UCEED (for B.Des)"),
            topColleges = listOf("SPA Delhi", "IIT Roorkee / Kharagpur", "CEPT Ahmedabad", "NIT Calicut"),
            roadmapSteps = listOf(
                "Class 9–10: Practice spatial sketching, geometry & visual observation.",
                "Class 11–12: Keep Maths compulsory and build a drawing portfolio.",
                "College: Complete B.Arch studio projects + 6-month architectural internship."
            ),
            salaryRangeHint = "₹4–16+ LPA"
        ),
        CareerOption(
            id = "doctor_mbbs",
            title = "Doctor & Surgeon (MBBS / BDS)",
            stream = CareerStream.SCIENCE_PCB,
            summary = "Diagnose and treat patients, perform surgeries, and advance public healthcare.",
            requiredQualification = "Class 12 with Physics, Chemistry & Biology (PCB) + NEET UG",
            degreeCourses = listOf("MBBS (5.5 Years)", "BDS (Dental)", "BAMS / BHMS"),
            entranceExams = listOf("NEET UG", "NEET PG / INI-CET (Specialization)"),
            topColleges = listOf("AIIMS New Delhi", "CMC Vellore", "AFMC Pune", "JIPMER Puducherry", "MAMC Delhi"),
            roadmapSteps = listOf(
                "Class 9–10: Master Life Processes, Genetics basics & Human Anatomy.",
                "Class 11–12: Deep NCERT Biology, Chemistry & Physics numericals.",
                "MBBS: 4.5 years clinical study + 1-year compulsory internship."
            ),
            salaryRangeHint = "₹7–24+ LPA (higher after MD/MS)"
        ),
        CareerOption(
            id = "biotech_research",
            title = "Biotechnologist & Geneticist",
            stream = CareerStream.SCIENCE_PCB,
            summary = "Develop vaccines, medicines, gene therapies, and sustainable agriculture solutions.",
            requiredQualification = "Class 12 PCB (or PCMB) + B.Sc / B.Tech Biotechnology",
            degreeCourses = listOf("B.Sc Biotechnology", "B.Tech Bioengineering", "Integrated M.Sc Life Sciences"),
            entranceExams = listOf("CUET UG", "IAT (IISER)", "NEST (NISER)", "JEE Main (for B.Tech)"),
            topColleges = listOf("IISER Pune / Kolkata", "IISc Bengaluru", "IIT Madras", "JNU / DU"),
            roadmapSteps = listOf(
                "Class 9–10: Build curiosity in cells, DNA, ecosystems & lab hygiene.",
                "Class 11–12: Focus on Genetics, Biomolecules & Organic Chemistry.",
                "College: Pursue lab research, M.Sc/PhD for scientist roles."
            ),
            salaryRangeHint = "₹4–15+ LPA"
        ),
        CareerOption(
            id = "chartered_accountant",
            title = "Chartered Accountant (CA)",
            stream = CareerStream.COMMERCE,
            summary = "Lead corporate auditing, taxation, financial strategy, and regulatory compliance.",
            requiredQualification = "Class 12 (Commerce preferred) + ICAI CA Foundation, Intermediate & Final",
            degreeCourses = listOf("CA (ICAI)", "B.Com (Hons) alongside CA", "CMA / CS"),
            entranceExams = listOf("CA Foundation", "CUET UG (for DU/B.Com)"),
            topColleges = listOf("SRCC Delhi", "St. Xavier's Mumbai", "Christ University", "ICAI Regional Chapters"),
            roadmapSteps = listOf(
                "Class 11–12: Master Accountancy, Business Studies & Economics.",
                "Post-12th: Clear CA Foundation & Intermediate exams.",
                "Articleship: 2 years practical training + CA Final exam."
            ),
            salaryRangeHint = "₹8–20+ LPA (fresh CA average)"
        ),
        CareerOption(
            id = "investment_mgmt",
            title = "Business Analyst & Management",
            stream = CareerStream.COMMERCE,
            summary = "Shape company growth, product strategy, fintech ventures, and investment portfolios.",
            requiredQualification = "Class 12 (any stream, Commerce/Maths helpful) + BBA / BMS / Economics + MBA",
            degreeCourses = listOf("IPM (BBA+MBA)", "B.A. (Hons) Economics", "B.Com (Hons)", "CFA"),
            entranceExams = listOf("IPMAT (IIM Indore/Rohtak)", "CUET UG", "CAT (for MBA)"),
            topColleges = listOf("IIM Indore / Ahmedabad", "SRCC & St. Stephen's DU", "NMIMS Mumbai", "ISB Hyderabad"),
            roadmapSteps = listOf(
                "Class 11–12: Focus on Statistics, Economics & Excel/data literacy.",
                "Undergrad: Lead campus clubs, case competitions & finance internships.",
                "Postgrad: Prepare CAT/GMAT or CFA Level 1."
            ),
            salaryRangeHint = "₹6–28+ LPA (varies by college & specialization)"
        ),
        CareerOption(
            id = "corporate_lawyer",
            title = "Advocate & Corporate Lawyer",
            stream = CareerStream.ARTS,
            summary = "Represent clients in courts, draft corporate contracts, and advise on tech & constitutional law.",
            requiredQualification = "Class 12 (any stream) + 5-year Integrated B.A. LL.B. (Hons)",
            degreeCourses = listOf("B.A. LL.B. (5 Years)", "BBA LL.B.", "LL.M. Specialization"),
            entranceExams = listOf("CLAT", "AILET", "SLAT", "CUET UG"),
            topColleges = listOf("NLSIU Bengaluru", "NLU Delhi", "NALSAR Hyderabad", "WBNUJS Kolkata"),
            roadmapSteps = listOf(
                "Class 9–10: Sharpen reading comprehension, debating & current affairs.",
                "Class 11–12: Prepare legal reasoning, English & GK for CLAT.",
                "Law School: Moot courts, court internships & Bar Council enrolment."
            ),
            salaryRangeHint = "₹6–22+ LPA (corporate law firms higher)"
        ),
        CareerOption(
            id = "civil_services",
            title = "Civil Services (IAS / IPS / IFS)",
            stream = CareerStream.ARTS,
            summary = "Serve the nation through public administration, diplomacy, policy, and governance.",
            requiredQualification = "Bachelor's degree in any discipline + UPSC Civil Services Exam (CSE)",
            degreeCourses = listOf("B.A. Political Science / History", "Public Policy", "Any Graduation Degree"),
            entranceExams = listOf("CUET UG", "UPSC CSE (Prelims, Mains, Interview)", "State PSC"),
            topColleges = listOf("St. Stephen's / Hindu College DU", "Presidency University", "JNU (PG)"),
            roadmapSteps = listOf(
                "Class 9–12: Build strong NCERT History, Polity, Geography & daily newspaper habit.",
                "Graduation: Pick an optional subject you genuinely enjoy.",
                "Final Year+: Dedicated Prelims + Mains answer writing practice."
            ),
            salaryRangeHint = "Government Pay Matrix Level 10+ & public allowances"
        ),
        CareerOption(
            id = "psychologist_media",
            title = "Psychologist & UX Researcher",
            stream = CareerStream.ARTS,
            summary = "Understand human behaviour, support mental wellness, and design empathetic products.",
            requiredQualification = "Class 12 (any stream; Psychology helpful) + B.A./B.Sc Psychology + M.A./M.Sc",
            degreeCourses = listOf("B.A. (Hons) Psychology", "B.Des UX Design", "Journalism & Mass Comm"),
            entranceExams = listOf("CUET UG", "NID DAT / UCEED (for Design)", "IIMC (PG Journalism)"),
            topColleges = listOf("LSR / JMI Delhi", "NIMHANS Bengaluru (PG)", "TISS Mumbai", "NID Ahmedabad"),
            roadmapSteps = listOf(
                "Class 11–12: Study Psychology, Sociology or Communication skills.",
                "Undergrad: Volunteer, run surveys & build research writing skills.",
                "Postgrad: Specialize in Clinical, Counselling, or UX Psychology."
            ),
            salaryRangeHint = "₹4–14+ LPA"
        )
    )

    val quizQuestions: List<CareerQuizQuestion> = listOf(
        CareerQuizQuestion(
            id = "q1",
            question = "Which type of school project excites you the most?",
            options = listOf(
                "Building a robot, app, or physics working model" to CareerStream.SCIENCE_PCM,
                "Studying the human body, plants, or lab experiments" to CareerStream.SCIENCE_PCB,
                "Running a mock startup, budget, or stock-market game" to CareerStream.COMMERCE,
                "Hosting a debate, writing an article, or designing a poster" to CareerStream.ARTS
            )
        ),
        CareerQuizQuestion(
            id = "q2",
            question = "What sounds like your strongest problem-solving style?",
            options = listOf(
                "Solving equations, puzzles, and writing step-by-step logic" to CareerStream.SCIENCE_PCM,
                "Observing living systems and diagnosing real-life health issues" to CareerStream.SCIENCE_PCB,
                "Analyzing numbers, profit/loss, and market trends" to CareerStream.COMMERCE,
                "Persuading people, storytelling, and understanding society" to CareerStream.ARTS
            )
        ),
        CareerQuizQuestion(
            id = "q3",
            question = "Which workplace would you enjoy 10 years from now?",
            options = listOf(
                "A tech lab, engineering studio, or aerospace facility" to CareerStream.SCIENCE_PCM,
                "A hospital, research institute, or biotech startup" to CareerStream.SCIENCE_PCB,
                "A corporate boardroom, bank, or your own business" to CareerStream.COMMERCE,
                "A courtroom, government office, media room, or design studio" to CareerStream.ARTS
            )
        ),
        CareerQuizQuestion(
            id = "q4",
            question = "Which subject feels most effortless to revise?",
            options = listOf(
                "Mathematics & Physics" to CareerStream.SCIENCE_PCM,
                "Biology & Chemistry" to CareerStream.SCIENCE_PCB,
                "Economics, Maths & Business Studies" to CareerStream.COMMERCE,
                "History, Political Science, English & Psychology" to CareerStream.ARTS
            )
        ),
        CareerQuizQuestion(
            id = "q5",
            question = "What impact do you want your career to create?",
            options = listOf(
                "Invent software, clean energy, or smart machines" to CareerStream.SCIENCE_PCM,
                "Save lives and discover new medicines" to CareerStream.SCIENCE_PCB,
                "Grow sustainable companies and create jobs" to CareerStream.COMMERCE,
                "Shape fair laws, public policy, culture, or human wellness" to CareerStream.ARTS
            )
        )
    )

    fun evaluateQuiz(answers: Map<String, CareerStream>): FirestoreCareerProfile {
        val counts = mutableMapOf(
            CareerStream.SCIENCE_PCM to 0,
            CareerStream.SCIENCE_PCB to 0,
            CareerStream.COMMERCE to 0,
            CareerStream.ARTS to 0
        )
        answers.values.forEach { stream ->
            counts[stream] = (counts[stream] ?: 0) + 1
        }
        val total = answers.size.coerceAtLeast(1)
        val pcmPct = ((counts[CareerStream.SCIENCE_PCM] ?: 0) * 100) / total
        val pcbPct = ((counts[CareerStream.SCIENCE_PCB] ?: 0) * 100) / total
        val comPct = ((counts[CareerStream.COMMERCE] ?: 0) * 100) / total
        val artsPct = ((counts[CareerStream.ARTS] ?: 0) * 100) / total
        val winner = counts.maxByOrNull { it.value }?.key ?: CareerStream.SCIENCE_PCM
        return FirestoreCareerProfile(
            recommendedStream = winner.name,
            pcmScore = pcmPct,
            pcbScore = pcbPct,
            commerceScore = comPct,
            artsScore = artsPct
        )
    }
}
