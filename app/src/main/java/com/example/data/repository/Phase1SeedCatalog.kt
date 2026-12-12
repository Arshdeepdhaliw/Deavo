package com.example.data.repository

import com.example.domain.model.SchemaTableSpec
import com.example.domain.model.ServiceCategory

object Phase1SeedCatalog {
    val defaultCategories: List<ServiceCategory> = listOf(
        ServiceCategory(
            id = "cat-ac-repair",
            slug = "ac-repair",
            nameEn = "AC Repair & Service",
            nameHi = "एसी मरम्मत और सर्विस",
            descriptionEn = "Split & window AC gas refill, cooling fix, jet cleaning",
            descriptionHi = "स्प्लिट और विंडो एसी गैस रिफिल, कूलिंग और सफाई",
            iconKey = "ac_unit",
            sortOrder = 1
        ),
        ServiceCategory(
            id = "cat-fan-repair",
            slug = "fan-repair",
            nameEn = "Fan & Appliance",
            nameHi = "पंखा और उपकरण",
            descriptionEn = "Ceiling, exhaust, pedestal fan & cooler motor repair",
            descriptionHi = "सीलिंग, एग्जॉस्ट, पेडेस्टल पंखा और कूलर रिपेयर",
            iconKey = "toys_fan",
            sortOrder = 2
        ),
        ServiceCategory(
            id = "cat-electrician",
            slug = "electrician",
            nameEn = "Electrician",
            nameHi = "इलेक्ट्रीशियन",
            descriptionEn = "MCB, switchboard, inverter wiring & short-circuit fix",
            descriptionHi = "एमसीबी, स्विचबोर्ड, इन्वर्टर वायरिंग और फॉल्ट सुधार",
            iconKey = "electrical_services",
            sortOrder = 3
        ),
        ServiceCategory(
            id = "cat-plumber",
            slug = "plumber",
            nameEn = "Plumber",
            nameHi = "प्लंबर",
            descriptionEn = "Tap leak, pipe block, motor, tank & bathroom fittings",
            descriptionHi = "नल लीकेज, पाइप ब्लॉक, मोटर, टंकी और बाथरूम फिटिंग",
            iconKey = "plumbing",
            sortOrder = 4
        ),
        ServiceCategory(
            id = "cat-car-repair",
            slug = "car-repair",
            nameEn = "Car Mechanic",
            nameHi = "कार मैकेनिक",
            descriptionEn = "Jumpstart, AC check, brake, battery & doorstep service",
            descriptionHi = "जंपस्टार्ट, एसी जांच, ब्रेक, बैटरी और डोरस्टेप सर्विस",
            iconKey = "directions_car",
            sortOrder = 5
        ),
        ServiceCategory(
            id = "cat-bike-repair",
            slug = "bike-repair",
            nameEn = "Bike & Scooter",
            nameHi = "बाइक और स्कूटर",
            descriptionEn = "Puncture, clutch, oil change, starting & breakdown help",
            descriptionHi = "पंक्चर, क्लच, ऑयल चेंज, स्टार्टिंग और ब्रेकडाउन मदद",
            iconKey = "two_wheeler",
            sortOrder = 6
        )
    )

    val phase1SchemaTables: List<SchemaTableSpec> = listOf(
        SchemaTableSpec(
            tableName = "profiles",
            purposeEn = "User identity, +91 phone, role, language & DPDP consent timestamp",
            purposeHi = "उपयोगकर्ता पहचान, +91 फ़ोन, भूमिका, भाषा और DPDP सहमति समय",
            rlsRuleSummaryEn = "Owner & Admin only; phone hidden until job is hired via secure RPC",
            rlsRuleSummaryHi = "केवल मालिक और एडमिन; काम हायर होने तक फ़ोन नंबर छिपा रहता है"
        ),
        SchemaTableSpec(
            tableName = "workers",
            purposeEn = "Govt ID KYC (Aadhaar/PAN/DL), selfie path, skills, radius & wallet",
            purposeHi = "सरकारी आईडी KYC, सेल्फ़ी, कौशल, सेवा क्षेत्र और वॉलेट",
            rlsRuleSummaryEn = "Approved workers visible; verification_status & wallet locked to Admin/Edge Fn",
            rlsRuleSummaryHi = "सत्यापित मददगार दिखते हैं; स्टेटस और वॉलेट एडमिन द्वारा सुरक्षित"
        ),
        SchemaTableSpec(
            tableName = "categories",
            purposeEn = "Bilingual EN/HI home & vehicle service categories",
            purposeHi = "द्विभाषी अंग्रेज़ी/हिन्दी घर और वाहन सेवा श्रेणियाँ",
            rlsRuleSummaryEn = "Active rows public to signed-in users; writes Admin-only",
            rlsRuleSummaryHi = "सक्रिय श्रेणियाँ सभी के लिए पठनीय; बदलाव केवल एडमिन के लिए"
        ),
        SchemaTableSpec(
            tableName = "jobs",
            purposeEn = "Customer requests (max 3 photos, map pin, open -> hired -> worker_done -> completed)",
            purposeHi = "ग्राहक कार्य अनुरोध (अधिकतम 3 फ़ोटो, मैप पिन और लाइव स्टेटस)",
            rlsRuleSummaryEn = "Open jobs visible to verified workers; hired jobs scoped to pair",
            rlsRuleSummaryHi = "खुले काम सत्यापित मददगारों को दिखते हैं; हायर काम केवल दोनों पक्षों को"
        ),
        SchemaTableSpec(
            tableName = "offers",
            purposeEn = "Price quotes & ETA submitted by verified workers",
            purposeHi = "सत्यापित मददगारों द्वारा भेजे गए मूल्य और समय प्रस्ताव",
            rlsRuleSummaryEn = "INSERT strictly requires workers.verification_status = 'approved'",
            rlsRuleSummaryHi = "केवल आईडी-सत्यापित मददगार ही ऑफ़र भेज सकते हैं"
        ),
        SchemaTableSpec(
            tableName = "payments",
            purposeEn = "Razorpay order/payment IDs, commission %, 18% GST on commission & worker net",
            purposeHi = "Razorpay भुगतान, कमीशन %, कमीशन पर 18% GST और शुद्ध आय",
            rlsRuleSummaryEn = "SELECT by participant/Admin; writes strictly via Edge Functions",
            rlsRuleSummaryHi = "केवल संबंधित पक्ष देख सकते हैं; बदलाव केवल सर्वर Edge Function से"
        ),
        SchemaTableSpec(
            tableName = "escrow_ledger",
            purposeEn = "Immutable append-only hold, release, 48h auto-release & refund audit trail",
            purposeHi = "एस्क्रो होल्ड, रिलीज़, 48-घंटे ऑटो-रिलीज़ और रिफ़ंड का स्थायी लेज़र",
            rlsRuleSummaryEn = "Append-only server ledger; zero client INSERT/UPDATE/DELETE",
            rlsRuleSummaryHi = "केवल सर्वर द्वारा लेखन; क्लाइंट से कोई बदलाव संभव नहीं"
        ),
        SchemaTableSpec(
            tableName = "reviews",
            purposeEn = "1–5 star ratings and feedback linked to completed jobs",
            purposeHi = "पूरे हुए कार्यों से जुड़ी 1–5 स्टार रेटिंग और समीक्षा",
            rlsRuleSummaryEn = "INSERT allowed ONLY when jobs.status = 'completed'",
            rlsRuleSummaryHi = "समीक्षा केवल काम 'completed' होने के बाद ही दी जा सकती है"
        ),
        SchemaTableSpec(
            tableName = "messages",
            purposeEn = "In-app chat scoped to job participants",
            purposeHi = "काम के ग्राहक और मददगार के बीच इन-ऐप चैट",
            rlsRuleSummaryEn = "Scoped to customer and offering/hired worker",
            rlsRuleSummaryHi = "केवल संबंधित ग्राहक और मददगार के लिए सीमित"
        ),
        SchemaTableSpec(
            tableName = "disputes",
            purposeEn = "Escalated job issues pausing 48h auto-release until Admin resolution",
            purposeHi = "विवाद रिपोर्ट जो एडमिन समाधान तक ऑटो-रिलीज़ रोकती है",
            rlsRuleSummaryEn = "Participant INSERT; resolution Admin-only",
            rlsRuleSummaryHi = "ग्राहक/मददगार दर्ज कर सकते हैं; समाधान केवल एडमिन द्वारा"
        ),
        SchemaTableSpec(
            tableName = "notifications",
            purposeEn = "Bilingual push & in-app alerts for offers, hire, completion & payouts",
            purposeHi = "नए ऑफ़र, हायर, कार्य पूर्ण और भुगतान के द्विभाषी अलर्ट",
            rlsRuleSummaryEn = "Strictly scoped to user_id = auth.uid()",
            rlsRuleSummaryHi = "केवल स्वयं के नोटिफिकेशन देखने और पढ़ने की अनुमति"
        ),
        SchemaTableSpec(
            tableName = "payouts",
            purposeEn = "Worker bank/UPI withdrawal requests via Razorpay Route",
            purposeHi = "मददगार बैंक/UPI निकासी अनुरोध (Razorpay Route)",
            rlsRuleSummaryEn = "Verified worker INSERT; status transitions server-only",
            rlsRuleSummaryHi = "केवल सत्यापित मददगार अनुरोध कर सकते हैं; स्टेटस अपडेट सर्वर-ओनली"
        ),
        SchemaTableSpec(
            tableName = "platform_settings",
            purposeEn = "Configurable commission %, 18% GST rate & auto-release window",
            purposeHi = "कमीशन %, 18% GST दर और ऑटो-रिलीज़ समय सेटिंग्स",
            rlsRuleSummaryEn = "Authenticated read; Admin-only updates",
            rlsRuleSummaryHi = "लॉग-इन उपयोगकर्ता देख सकते हैं; बदलाव केवल एडमिन द्वारा"
        )
    )
}
