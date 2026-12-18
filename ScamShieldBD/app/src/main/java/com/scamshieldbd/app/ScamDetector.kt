package com.scamshieldbd.app

enum class ScanStatus {
    SAFE,
    SUSPICIOUS,
    SCAM
}

data class ScanResult(
    val text: String,
    val sender: String? = null,
    val status: ScanStatus,
    val riskScore: Int,
    val reasons: List<String>,
    val detectedUrls: List<String>,
    val timestamp: Long = System.currentTimeMillis()
) {
    val isBlocked: Boolean
        get() = riskScore >= ScamDetector.NOTIFY_THRESHOLD
}

object ScamDetector {

    const val SUSPICIOUS_THRESHOLD = 40
    const val SCAM_THRESHOLD = 70
    const val NOTIFY_THRESHOLD = 50

    private val urlRegex = Regex(
        """(https?://[^\s<>"']+|www\.[^\s<>"']+|[a-zA-Z0-9\-]+(?:\.[a-zA-Z0-9\-]+)*\.(?:com|net|org|info|bd|ly|io|co|me|cc|biz|xyz|top|click|link|site|online|live|store|vip|icu|sbs|cfd|cyou|buzz|club|shop|fun|win|loan|work|monster|rest|bar|app|dev|page|apk|tk|ml|cf|ga|gq|pw|at|gy|gd|id|ru|in|tv|be)(?:/[^\s<>"']*)?)""",
        RegexOption.IGNORE_CASE
    )

    private val ipRegex = Regex(
        """\b(?:\d{1,3}\.){3}\d{1,3}(?::\d{2,5})?\b"""
    )

    private val dangerousFileUrlRegex = Regex(
        """(?i)\.(apk|xapk|apks|exe|msi|bat|scr|vbs)(?:$|[?#])"""
    )

    private val phishingUrlKeywordRegex = Regex(
        """(?i)(login|signin|sign-in|verify|verification|secure|update|claim|bonus|reward|gift|prize|spin|vote|kyc|otp|wallet|recover|unlock|auth|password|free-mb|freemb)"""
    )

    private val otpRequestRegex = Regex(
        """(?i)(otp|pin|password|passcode|verification code|secret code).{0,60}(share|send|reply|tell|submit|call|dijiye|pathan|pathiye|জানান|পাঠান)"""
    )

    private val shortenedDomains = listOf(
        "bit.ly",
        "tinyurl.com",
        "t.ly",
        "rb.gy",
        "cutt.ly",
        "shorturl.at",
        "tiny.cc",
        "rebrand.ly",
        "ow.ly",
        "is.gd",
        "v.gd",
        "buff.ly",
        "s.id",
        "clck.ru",
        "short.io",
        "bitly.cx",
        "dub.sh"
    )

    private val suspiciousTlds = listOf(
        "xyz",
        "top",
        "click",
        "link",
        "site",
        "online",
        "live",
        "store",
        "vip",
        "icu",
        "sbs",
        "cfd",
        "cyou",
        "buzz",
        "club",
        "win",
        "loan",
        "work",
        "shop",
        "fun",
        "monster",
        "rest",
        "bar",
        "tk",
        "ml",
        "cf",
        "ga",
        "gq",
        "pw",
        "cc"
    )

    private val officialDomains = listOf(
        "bkash.com",
        "nagad.com.bd",
        "dutchbanglabank.com",
        "dbbl.com.bd",
        "citybank.com.bd",
        "bracbank.com",
        "ebl.com.bd",
        "pubalibank.com.bd",
        "sonalibank.com.bd",
        "upaybd.com",
        "rocket.com.bd",
        "bb.org.bd",
        "bangladeshbank.org.bd",
        "gov.bd",
        "edu.bd",
        "ac.bd",
        "google.com",
        "youtube.com",
        "youtu.be",
        "facebook.com",
        "fb.com",
        "fb.watch",
        "messenger.com",
        "m.me",
        "instagram.com",
        "whatsapp.com",
        "tiktok.com",
        "wikipedia.org",
        "github.com",
        "linkedin.com",
        "microsoft.com",
        "apple.com",
        "daraz.com.bd",
        "pathao.com",
        "shohoz.com",
        "prothomalo.com",
        "thedailystar.net",
        "bdnews24.com",
        "binance.com",
        "paypal.com"
    )

    fun scan(rawText: String, sender: String? = null): ScanResult {
        val text = rawText.trim()

        if (text.isBlank()) {
            return ScanResult(
                text = text,
                sender = sender,
                status = ScanStatus.SAFE,
                riskScore = 0,
                reasons = emptyList(),
                detectedUrls = emptyList()
            )
        }

        val lower = text.lowercase()
        var score = 0
        val reasons = mutableListOf<String>()

        fun addScore(points: Int, reason: String) {
            score += points
            if (reason.isNotBlank() && reason !in reasons) {
                reasons.add(reason)
            }
        }

        val urls = extractUrls(text)
        val hasUrl = urls.isNotEmpty()

        var hasShortenedLink = false
        var hasIpLink = false
        var hasLookalikeLink = false
        var hasInsecureHttp = false
        var hasOfficialLink = false
        var hasDangerousFileLink = false
        var hasSuspiciousTldLink = false
        var hasPhishingKeywordInUrl = false
        var hasNonOfficialLink = false

        for (url in urls) {
            val domain = domainOf(url)

            if (isOfficialDomain(domain)) {
                hasOfficialLink = true
                continue
            }

            hasNonOfficialLink = true
            if (isShortenedDomain(domain)) hasShortenedLink = true
            if (ipRegex.containsMatchIn(domain)) hasIpLink = true
            if (isLookalikeBrandDomain(domain)) hasLookalikeLink = true
            if (isSuspiciousTldDomain(domain)) hasSuspiciousTldLink = true
            if (dangerousFileUrlRegex.containsMatchIn(url)) hasDangerousFileLink = true
            if (phishingUrlKeywordRegex.containsMatchIn(url)) hasPhishingKeywordInUrl = true
            if (url.startsWith("http://", ignoreCase = true)) hasInsecureHttp = true
        }

        val hasHighConfidenceDoNotShareWarning = containsAny(
            lower,
            listOf(
                "do not share",
                "don't share",
                "never share",
                "do not disclose",
                "কাউকে জানাবেন না",
                "শেয়ার করবেন না",
                "কারো সঙ্গে শেয়ার করবেন না",
                "কারো সাথে শেয়ার করবেন না"
            )
        )

        val mfsWords = listOf(
            "bkash", "বিকাশ",
            "nagad", "নগদ",
            "rocket", "রকেট",
            "upay", "উপায়",
            "dbbl", "ডাচ-বাংলা",
            "mobile banking", "মোবাইল ব্যাংকিং"
        )

        val brandWords = mfsWords + listOf(
            "bangladesh bank",
            "বাংলাদেশ ব্যাংক",
            "police",
            "পুলিশ"
        )

        val urgencyWords = listOf(
            "urgent",
            "immediately",
            "within 24 hours",
            "within 2 hours",
            "within 12 hours",
            "right now",
            "এখনই",
            "জরুরি",
            "২৪ ঘণ্টার মধ্যে",
            "আজকের মধ্যে",
            "ekhoni",
            "shighro"
        )

        val feeWords = listOf(
            "fee",
            "advance payment",
            "registration fee",
            "processing fee",
            "claim fee",
            "delivery charge",
            "ডেলিভারি চার্জ",
            "ফি পরিশোধ",
            "অগ্রিম পেমেন্ট",
            "payment korun",
            "পেমেন্ট করুন"
        )

        val hasUrgency = containsAny(lower, urgencyWords)
        val hasFeeRequest = containsAny(lower, feeWords)

        // 1. PIN / OTP / password theft
        val pinKeywords = listOf(
            "otp",
            "pin number",
            "pin code",
            "password",
            "passcode",
            "verification code",
            "secret code",
            "confirm code",
            "ওটিপি",
            "পিন নম্বর",
            "পিন কোড",
            "পিন",
            "পাসওয়ার্ড",
            "পাসকোড",
            "ভেরিফিকেশন কোড",
            "গোপন কোড",
            "কনফার্মেশন কোড"
        )

        val requestWords = listOf(
            "share",
            "send",
            "send me",
            "reply",
            "tell us",
            "give me",
            "submit",
            "call this number",
            "call now",
            "এই নম্বরে পাঠান",
            "পাঠিয়ে দিন",
            "পাঠিয়ে দাও",
            "জানিয়ে দিন",
            "জানান",
            "বলুন",
            "বলো",
            "দিয়ে দিন",
            "শেয়ার করুন",
            "কল করুন",
            "otp din",
            "pin din",
            "code din",
            "pathiye din",
            "diye din"
        )

        val hasPinKeyword = containsAny(lower, pinKeywords)
        val asksToShare = containsAny(lower, requestWords)
        val hasBrandMention = containsAny(lower, mfsWords)
        val pinByRegex = otpRequestRegex.containsMatchIn(text)

        if (
            !hasHighConfidenceDoNotShareWarning &&
            hasPinKeyword &&
            (pinByRegex || asksToShare)
        ) {
            val points = if (hasBrandMention) 55 else 45
            addScore(
                points,
                "PIN/OTP চাওয়া হয়েছে • PIN/OTP requested — legitimate companies never ask for this"
            )
        }

        // 2. Account block and KYC threats
        val blockThreats = listOf(
            "account will be blocked",
            "account blocked",
            "account will be closed",
            "suspend your account",
            "account suspended",
            "blocked within",
            "অ্যাকাউন্ট বন্ধ",
            "অ্যাকাউন্ট ব্লক",
            "অ্যাকাউন্ট সাসপেন্ড",
            "বন্ধ হয়ে যাবে",
            "ব্লক হয়ে যাবে",
            "বন্ধ করা হবে",
            "block hoye jabe",
            "account bondho",
            "bondho hoye jabe"
        )

        val kycThreats = listOf(
            "kyc update",
            "update your kyc",
            "kyc verify",
            "kyc korun",
            "কেওয়াইসি আপডেট",
            "কেওয়াইসি করুন",
            "verify your account",
            "account verification",
            "verify korun",
            "ভেরিফাই করুন",
            "আপনার অ্যাকাউন্ট যাচাই",
            "validate your account",
            "account validate"
        )

        val hasBlockThreat = containsAny(lower, blockThreats)
        val hasKycThreat = containsAny(lower, kycThreats)

        if (hasBlockThreat) {
            addScore(
                30,
                "অ্যাকাউন্ট বন্ধের হুমকি • Account block or suspension threat"
            )
        }

        if (hasKycThreat) {
            addScore(
                25,
                "KYC/অ্যাকাউন্ট যাচাইয়ের চাপ • Pressured KYC or account verification"
            )
        }

        if ((hasBlockThreat || hasKycThreat) && hasUrgency) {
            addScore(
                10,
                "জরুরি সময়সীমার চাপ • Urgent deadline pressure"
            )
        }

        // 3. Fake lottery / prize
        val lotteryWords = listOf(
            "lottery",
            "prize money",
            "claim your prize",
            "claim prize",
            "you won",
            "you are a winner",
            "lottery winner",
            "jackpot",
            "লটারি",
            "পুরস্কার জিতেছেন",
            "আপনি জিতেছেন",
            "বিজয়ী হয়েছেন",
            "জ্যাকপট",
            "কোটি টাকা জিতেছেন",
            "crore winner"
        )

        val hasLottery = containsAny(lower, lotteryWords)

        if (hasLottery) {
            addScore(
                35,
                "লটারি/পুরস্কারের প্রলোভন • Fake lottery or prize claim"
            )

            if (hasUrl || hasFeeRequest || containsAny(lower, listOf("call now", "কল করুন"))) {
                addScore(
                    15,
                    "পুরস্কার দাবির নামে ফি বা লিংক • Fee or link requested to claim prize"
                )
            }
        }

        // 4. Fake courier / parcel
        val courierWords = listOf(
            "courier",
            "parcel",
            "package",
            "delivery",
            "customs duty",
            "parcel held",
            "পার্সেল",
            "কুরিয়ার",
            "ডেলিভারি",
            "প্যাকেজ",
            "ডেলিভারি চার্জ"
        )

        val courierActionWords = listOf(
            "pay",
            "payment",
            "fee",
            "customs",
            "call now",
            "release your parcel",
            "পেমেন্ট করুন",
            "পরিশোধ করুন",
            "কল করুন"
        )

        if (containsAny(lower, courierWords)) {
            if (hasUrl || containsAny(lower, courierActionWords)) {
                addScore(
                    30,
                    "ভুয়া পার্সেল/ডেলিভারি ফি • Fake parcel or delivery-fee scam"
                )
            } else {
                addScore(
                    15,
                    "পার্সেল/ডেলিভারির দাবি • Parcel claim — verify using the official courier app"
                )
            }
        }

        // 5. Loan scams
        val loanWords = listOf(
            "easy loan",
            "personal loan",
            "instant loan",
            "loan offer",
            "loan without collateral",
            "no collateral loan",
            "লোন পেতে",
            "লোনের সুবিধা",
            "ঋণ পেতে"
        )

        val loanRiskWords = listOf(
            "advance",
            "registration fee",
            "bkash korun",
            "payment korun",
            "whatsapp",
            "telegram",
            "অগ্রিম",
            "রেজিস্ট্রেশন ফি",
            "পেমেন্ট করুন"
        )

        if (containsAny(lower, loanWords)) {
            if (containsAny(lower, loanRiskWords)) {
                addScore(
                    35,
                    "ভুয়া লোন ও অগ্রিম ফি • Fake loan with advance-fee request"
                )
            } else {
                addScore(
                    20,
                    "লোনের প্রলোভন • Loan offer — verify the lender independently"
                )
            }
        }

        // 6. Fake jobs
        val jobWords = listOf(
            "work from home",
            "ঘরে বসে কাজ",
            "ঘরে বসে আয়",
            "part-time job",
            "part time job",
            "daily income",
            "প্রতিদিন আয়",
            "earn 5000",
            "5000 daily",
            "no experience job",
            "online job offer",
            "job offer"
        )

        val jobRiskWords = listOf(
            "registration fee",
            "pay now",
            "advance",
            "whatsapp",
            "telegram",
            "রেজিস্ট্রেশন ফি",
            "অগ্রিম পেমেন্ট",
            "এখনই পেমেন্ট করুন"
        )

        if (containsAny(lower, jobWords)) {
            if (containsAny(lower, jobRiskWords)) {
                addScore(
                    35,
                    "ভুয়া চাকরি ও রেজিস্ট্রেশন ফি • Fake job requiring payment"
                )
            } else {
                addScore(
                    20,
                    "সন্দেহজনক চাকরির অফার • Suspicious job offer"
                )
            }
        }

        // 7. Investment / double-money scams
        val investmentWords = listOf(
            "double your money",
            "double money",
            "double profit",
            "guaranteed profit",
            "guaranteed return",
            "investment opportunity",
            "crypto profit",
            "trading profit",
            "দ্বিগুণ লাভ",
            "ডাবল লাভ",
            "গ্যারান্টিযুক্ত লাভ"
        )

        if (containsAny(lower, investmentWords)) {
            addScore(
                30,
                "দ্বিগুণ লাভের প্রলোভন • Guaranteed-profit or double-money investment scam"
            )
        }

        // 8. Urgent money-transfer impersonation
        val identityClaimWords = listOf(
            "আমি আপনার",
            "আমি তোমার",
            "ami mama",
            "mama bolchi",
            "sir bolchi",
            "officer bolchi",
            "bank theke bolchi",
            "this is bank",
            "banker speaking",
            "officer speaking",
            "police officer",
            "bkash official",
            "nagad official",
            "বিকাশ থেকে বলছি",
            "নগদ থেকে বলছি",
            "ব্যাংক থেকে বলছি"
        )

        val moneyRequestWords = listOf(
            "টাকা পাঠান",
            "টাকা পাঠাও",
            "send money",
            "transfer money",
            "send tk",
            "payment korun",
            "পেমেন্ট করুন"
        )

        val urgentMoneyWords = listOf(
            "send money urgently",
            "urgent money transfer",
            "urgently send money",
            "send tk urgently",
            "money needed urgently",
            "টাকা পাঠান এখনই",
            "টাকা পাঠাও এখনই",
            "জরুরি ভিত্তিতে টাকা পাঠান",
            "জরুরি টাকা দরকার"
        )

        if (
            containsAny(lower, identityClaimWords) &&
            containsAny(lower, moneyRequestWords)
        ) {
            addScore(
                20,
                "পরিচয় ধারণ করে টাকা চাওয়া • Possible identity impersonation requesting money"
            )
        }

        if (containsAny(lower, urgentMoneyWords)) {
            addScore(
                25,
                "জরুরি টাকা পাঠানোর চাপ • Urgent money-transfer pressure"
            )
        }

        // 9. Sender-brand impersonation with a link
        val senderLower = sender?.lowercase().orEmpty()
        val senderClaimsBrand = brandWords.any { brand ->
            brand.isNotBlank() && senderLower.contains(brand)
        }

        if (senderClaimsBrand && hasUrl && !hasOfficialLink) {
            addScore(
                15,
                "ব্র্যান্ডের নামে সন্দেহজনক লিংক • Brand impersonation with suspicious link"
            )
        }

        // 10. URL / phishing-link & chat clickbait analysis
        val chatPhishingBaitWords = listOf(
            "এই ছবিটা তোর",
            "এই ছবিটা তোমার",
            "এই ভিডিওটা তোর",
            "এই ভিডিওটা তোমার",
            "ছবিটা দেখো",
            "ভিডিওটা দেখ",
            "is this you",
            "is this your photo",
            "you in this video",
            "লিংকে ক্লিক",
            "লিঙ্কে ক্লিক",
            "লিংকে ঢুকে",
            "লিঙ্কে ঢুকে",
            "ভোট দিন",
            "ভোট দাও",
            "vote for me",
            "ফ্রি এমবি",
            "ফ্রি ইন্টারনেট",
            "free mb",
            "free internet",
            "free data",
            "ঈদ বোনাস",
            "বিনামূল্যে উপহার",
            "free gift",
            "spin and win"
        )

        if (hasNonOfficialLink && containsAny(lower, chatPhishingBaitWords)) {
            addScore(
                35,
                "চ্যাট ফিশিং প্রলোভন ও লিংক • Chat phishing clickbait with external link"
            )
        }

        if (hasDangerousFileLink) {
            addScore(
                75,
                "ক্ষতিকর APK/ফাইল ডাউনলোড লিংক • Dangerous APK or executable download link"
            )
        }

        if (hasLookalikeLink) {
            addScore(
                65,
                "ভুয়া/নকল ব্র্যান্ড ফিশিং ডোমেইন • Fake or lookalike brand phishing domain"
            )
        }

        if (hasIpLink) {
            addScore(
                60,
                "IP ঠিকানার সন্দেহজনক লিংক • Suspicious raw IP-based URL"
            )
        }

        if (hasShortenedLink) {
            addScore(
                50,
                "ছোট/লুকানো লিংক — আসল গন্তব্য লুকানো • Shortened URL hiding destination"
            )
        }

        if (hasSuspiciousTldLink) {
            addScore(
                50,
                "ঝুঁকিপূর্ণ ডোমেইন এক্সটেনশন (.xyz/.top/.vip ইত্যাদি) • High-risk phishing TLD detected"
            )
        }

        if (hasPhishingKeywordInUrl) {
            addScore(
                25,
                "ফিশিং ধাঁচের লিংক (login/verify/claim/bonus) • Phishing keywords inside link"
            )
        }

        if (hasInsecureHttp) {
            addScore(
                25,
                "অনিরাপদ HTTP লিংক • Unencrypted insecure HTTP link"
            )
        }

        if (
            hasNonOfficialLink &&
            !hasShortenedLink &&
            !hasIpLink &&
            !hasLookalikeLink &&
            !hasDangerousFileLink &&
            !hasSuspiciousTldLink
        ) {
            addScore(
                15,
                "অপরিচিত লিংক • Unfamiliar external link — verify before opening"
            )
        }

        val finalScore = score.coerceIn(0, 100)

        val status = when {
            finalScore >= SCAM_THRESHOLD -> ScanStatus.SCAM
            finalScore >= SUSPICIOUS_THRESHOLD -> ScanStatus.SUSPICIOUS
            else -> ScanStatus.SAFE
        }

        return ScanResult(
            text = text,
            sender = sender,
            status = status,
            riskScore = finalScore,
            reasons = reasons.distinct(),
            detectedUrls = urls,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun containsAny(
        text: String,
        keywords: Collection<String>
    ): Boolean {
        return keywords.any { keyword ->
            text.contains(keyword.lowercase())
        }
    }

    private fun extractUrls(text: String): List<String> {
        return urlRegex
            .findAll(text)
            .map {
                it.value.trimEnd('.', ',', ')', ']', '>', '"', '\'')
            }
            .filter { it.contains('.') }
            .distinct()
            .toList()
    }

    private fun domainOf(url: String): String {
        var domain = url.lowercase().trim()
        domain = domain.removePrefix("https://")
        domain = domain.removePrefix("http://")
        domain = domain.removePrefix("www.")

        return domain
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')
    }

    private fun isOfficialDomain(domain: String): Boolean {
        return officialDomains.any { official ->
            domain == official || domain.endsWith(".$official")
        }
    }

    private fun isShortenedDomain(domain: String): Boolean {
        return shortenedDomains.any { shortened ->
            domain == shortened || domain.endsWith(".$shortened")
        }
    }

    private fun isSuspiciousTldDomain(domain: String): Boolean {
        if (isOfficialDomain(domain)) return false
        val tld = domain.substringAfterLast('.', "")
        return tld.isNotBlank() && tld in suspiciousTlds
    }

    private fun isLookalikeBrandDomain(domain: String): Boolean {
        if (isOfficialDomain(domain)) return false

        val brands = listOf(
            "bkash",
            "nagad",
            "rocket",
            "upay",
            "dutchbangla",
            "dbbl",
            "citybank",
            "bracbank",
            "eblbank",
            "bangladeshbank",
            "sonalibank",
            "pubalibank",
            "facebook",
            "messenger",
            "whatsapp",
            "instagram",
            "telegram",
            "google",
            "gmail",
            "tiktok",
            "freefire",
            "pubg",
            "daraz",
            "binance",
            "paypal"
        )

        return brands.any { brand ->
            domain.contains(brand) && domain != brand
        }
    }
}
