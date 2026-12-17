package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflinePhrasebookTest {
    @Test
    fun translatesCommonIraqiGreetingToPersian() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونك؟", true))
    }

    @Test
    fun translatesCommonPersianGreetingToIraqi() {
        assertEquals("شلونك؟", OfflinePhrasebook.translate("حالت چطوره؟", false))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("حال شما چطوره؟", false))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("حال شما چطور است؟", false))
    }

    @Test
    fun translatesHelloFromIraqiToPersian() {
        assertEquals("سلام", OfflinePhrasebook.translate("هلا", true))
    }

    @Test
    fun translatesHelloFromPersianToIraqi() {
        assertEquals("هلا", OfflinePhrasebook.translate("سلام", false))
        assertEquals("هلا، شلونك؟", OfflinePhrasebook.translate("سلام، حال شما چطوره؟", false))
        assertEquals("هلا، شلونك؟", OfflinePhrasebook.translate("سلام حال شما چطور است؟", false))
    }

    @Test
    fun normalizesArabicDiacriticsAndAlefVariants() {
        assertEquals("الان", OfflinePhrasebook.translate("هَسَّه", true))
    }

    @Test
    fun acceptsArabicAndPersianKeyboardLetterVariants() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونک", true))
        assertEquals("کجایی؟", OfflinePhrasebook.translate("وينک", true))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("حالت چطوره؟", false))
    }

    @Test
    fun ignoresArabicTatweelInWords() {
        assertEquals("الان", OfflinePhrasebook.translate("هــــسه", true))
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلــونك", true))
    }

    @Test
    fun normalizesRepeatedWhitespaceBetweenWords() {
        assertEquals("نمی‌دانم", OfflinePhrasebook.translate("ما   ادري", true))
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی   دانم", false))
    }

    @Test
    fun coversAdditionalIraqiEverydayQuestionsAndRequests() {
        assertEquals("این چیه؟", OfflinePhrasebook.translate("شنو هذا؟", true))
        assertEquals("اسمت چیه؟", OfflinePhrasebook.translate("شنو اسمك؟", true))
        assertEquals("کجا میری؟", OfflinePhrasebook.translate("وين رايح؟", true))
        assertEquals("نمی‌فهمم", OfflinePhrasebook.translate("ما افهم", true))
        assertEquals("آب می‌خوام", OfflinePhrasebook.translate("اريد ماي", true))
        assertEquals("قیمت چنده؟", OfflinePhrasebook.translate("شكد السعر؟", true))
        assertEquals("خداحافظ", OfflinePhrasebook.translate("مع السلامة", true))
    }

    @Test
    fun coversRequestedEverydayQuestionsInBothDirections() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونك؟", true))
        assertEquals("کجا میری؟", OfflinePhrasebook.translate("وين رايح؟", true))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("خوبی؟", false))
        assertEquals("اني وين؟", OfflinePhrasebook.translate("من کجا هستم؟", false))
        assertEquals("وين رايح اليوم؟", OfflinePhrasebook.translate("امروز کجا می‌روی؟", false))
        assertEquals("من کجا هستم؟", OfflinePhrasebook.translate("اني وين؟", true))
        assertEquals("امروز کجا میری؟", OfflinePhrasebook.translate("وين رايح اليوم؟", true))
    }

    @Test
    fun coversAdditionalPersianEverydayQuestionsAndRequests() {
        assertEquals("شنو هذا؟", OfflinePhrasebook.translate("این چیه؟", false))
        assertEquals("شنو اسمك؟", OfflinePhrasebook.translate("اسمت چیه؟", false))
        assertEquals("وين رايح؟", OfflinePhrasebook.translate("کجا میری؟", false))
        assertEquals("ما افهم", OfflinePhrasebook.translate("نمی‌فهمم", false))
        assertEquals("اريد ماي", OfflinePhrasebook.translate("آب می‌خوام", false))
        assertEquals("شكد السعر؟", OfflinePhrasebook.translate("قیمت چنده؟", false))
        assertEquals("مع السلامة", OfflinePhrasebook.translate("خداحافظ", false))
    }

    @Test
    fun coversAdditionalDailyAndTravelPhrasesIraqiToPersian() {
        assertEquals("هوا چطوره؟", OfflinePhrasebook.translate("شلون الجو؟", true))
        assertEquals("هوا گرمه", OfflinePhrasebook.translate("الجو حار", true))
        assertEquals("ایستگاه کجاست؟", OfflinePhrasebook.translate("وين المحطة؟", true))
        assertEquals("تاکسی می‌خواهم", OfflinePhrasebook.translate("اريد تاكسي", true))
        assertEquals("وقت ندارم", OfflinePhrasebook.translate("ما عندي وقت", true))
        assertEquals("با من تماس بگیر", OfflinePhrasebook.translate("اتصل بي", true))
        assertEquals("همه‌چی روبه‌راهه", OfflinePhrasebook.translate("كلشي تمام", true))
        assertEquals("اهل کجایی؟", OfflinePhrasebook.translate("انت منين", true))
        assertEquals("من اهل ایرانم", OfflinePhrasebook.translate("اني من ايران", true))
    }

    @Test
    fun coversAdditionalDailyAndTravelPhrasesPersianToIraqi() {
        assertEquals("شلون الجو؟", OfflinePhrasebook.translate("هوا چطوره؟", false))
        assertEquals("الجو حار", OfflinePhrasebook.translate("هوا گرمه", false))
        assertEquals("وين المحطة؟", OfflinePhrasebook.translate("ایستگاه کجاست؟", false))
        assertEquals("اريد تاكسي", OfflinePhrasebook.translate("تاکسی می‌خواهم", false))
        assertEquals("ما عندي وقت", OfflinePhrasebook.translate("وقت ندارم", false))
        assertEquals("اتصل بي", OfflinePhrasebook.translate("با من تماس بگیر", false))
        assertEquals("كلشي تمام", OfflinePhrasebook.translate("همه‌چی روبه‌راهه", false))
        assertEquals("انت منين؟", OfflinePhrasebook.translate("اهل کجایی؟", false))
        assertEquals("اني من ايران", OfflinePhrasebook.translate("من اهل ایرانم", false))
    }

    @Test
    fun doesNotInventTranslationForUnknownPhrase() {
        assertEquals(
            OfflinePhrasebook.UNKNOWN_TRANSLATION_MESSAGE,
            OfflinePhrasebook.translate("جمله ناشناخته", false)
        )
        assertEquals(null, OfflinePhrasebook.translateIfKnown("جمله ناشناخته", false))
    }

    @Test
    fun doesNotInventTranslationForUnknownIraqiPhrase() {
        assertTrue(
            OfflinePhrasebook.translate("جملة عراقية غير موجودة", true)
                .startsWith("این عبارت در واژه‌نامه آزمایشی نیست")
        )
    }

    @Test
    fun translatesMultipleKnownSentencesInOneInput() {
        assertEquals(
            "حالت چطوره؟ چه خبر؟",
            OfflinePhrasebook.translate("شلونك؟ شخبارك؟", true)
        )
        assertEquals(
            "شلونك؟ شخبارك؟",
            OfflinePhrasebook.translate("حالت چطوره؟ چه خبر؟", false)
        )
    }

    @Test
    fun doesNotReturnPartialTranslationWhenOneSentenceIsUnknown() {
        assertTrue(
            OfflinePhrasebook.translate("شلونك؟ جملة غير معروفة", true)
                .startsWith("این عبارت در واژه‌نامه آزمایشی نیست")
        )
    }

    @Test
    fun exactPhraseLookupPreservesIraqiDialectForKnownPersianGreeting() {
        assertEquals("شلونك؟", OfflinePhrasebook.translateIfKnown("حالت چطوره؟", false))
    }

    @Test
    fun exactPhraseLookupReturnsNullForUnknownInputInsteadOfPartialOutput() {
        assertEquals(null, OfflinePhrasebook.translateIfKnown("حالت چطوره؟ جمله ناشناخته", false))
    }

    @Test
    fun exactPhraseLookupSupportsBothDirections() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translateIfKnown("شلونك؟", true))
        assertEquals("شلونك؟", OfflinePhrasebook.translateIfKnown("حالت چطوره؟", false))
    }

    @Test
    fun handlesBlankInput() {
        assertEquals("", OfflinePhrasebook.translate("   ", true))
    }

    @Test
    fun translatesCommonIraqiLocationAndQuestionWords() {
        assertEquals("کجایی؟", OfflinePhrasebook.translate("وينك؟", true))
        assertEquals("چرا", OfflinePhrasebook.translate("ليش", true))
        assertEquals("چقدر", OfflinePhrasebook.translate("شكد", true))
    }

    @Test
    fun translatesCommonPersianLocationAndQuestionWords() {
        assertEquals("وينك؟", OfflinePhrasebook.translate("کجایی؟", false))
        assertEquals("ليش", OfflinePhrasebook.translate("چرا", false))
        assertEquals("شكد", OfflinePhrasebook.translate("چقدر", false))
    }

    @Test
    fun translatesCommonNeedAndKnowledgePhrases() {
        assertEquals("می‌خواهم", OfflinePhrasebook.translate("أريد", true))
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی‌دانم", false))
    }

    @Test
    fun translatesExistenceAndIntensityPhrases() {
        assertEquals("هست", OfflinePhrasebook.translate("أكو", true))
        assertEquals("خیلی", OfflinePhrasebook.translate("كلش", true))
        assertEquals("ماكو", OfflinePhrasebook.translate("نیست", false))
    }

    @Test
    fun ignoresTrailingQuestionAndSentencePunctuation() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونك؟!", true))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("حالت چطوره؟.", false))
    }

    @Test
    fun ignoresLeadingAndMixedArabicSentencePunctuation() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("؟! شلونك؟،", true))
        assertEquals("شلونك؟", OfflinePhrasebook.translate("... حالت چطوره؟!", false))
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("  ؟! شلونك؟،  ", true))
    }

    @Test
    fun ignoresPunctuationBetweenWordsInBothDirections() {
        assertEquals("این چیه؟", OfflinePhrasebook.translate("شنو، هذا؟", true))
        assertEquals("شنو هذا؟", OfflinePhrasebook.translate("این، چیه؟", false))
        assertEquals("بازار کجاست؟", OfflinePhrasebook.translate("وين! السوق؟", true))
        assertEquals("وين السوق؟", OfflinePhrasebook.translate("بازار، کجاست؟", false))
    }

    @Test
    fun removesExtendedArabicCombiningMarks() {
        assertEquals("الان", OfflinePhrasebook.translate("ه\u0610َسَّه", true))
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شل\u06E7ونك", true))
    }

    @Test
    fun treatsUnicodeSpaceSeparatorsAsOrdinaryWhitespace() {
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی\u00A0دانم", false))
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی\u202Fدانم", false))
    }

    @Test
    fun treatsUnicodePunctuationAsWordBoundaries() {
        assertEquals("این چیه؟", OfflinePhrasebook.translate("شنو—هذا…", true))
        assertEquals("وين السوق؟", OfflinePhrasebook.translate("بازار…کجاست", false))
    }

    @Test
    fun acceptsCommonIraqiFeminineGreetingSpellings() {
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونج", true))
        assertEquals("حالت چطوره؟", OfflinePhrasebook.translate("شلونچ", true))
        assertEquals("چه خبر؟", OfflinePhrasebook.translate("شخبارج", true))
        assertEquals("چه خبر؟", OfflinePhrasebook.translate("شخبارچ", true))
    }

    @Test
    fun coversAdditionalIraqiGreetingsAndEverydayPhrases() {
        assertEquals("حالتون چطوره؟", OfflinePhrasebook.translate("شلونكم", true))
        assertEquals("چه خبر؟", OfflinePhrasebook.translate("شخباركم", true))
        assertEquals("خوش آمدی", OfflinePhrasebook.translate("هلا بيك", true))
        assertEquals("فردا", OfflinePhrasebook.translate("باچر", true))
        assertEquals("الان", OfflinePhrasebook.translate("هسه", true))
        assertEquals("خواهش می‌کنم / به خاطر من", OfflinePhrasebook.translate("دخيلك", true))
        assertEquals("و علیکم السلام", OfflinePhrasebook.translate("وعليكم السلام", true))
    }


    @Test
    fun treatsPersianHalfSpaceAndOrdinarySpaceEquivalently() {
        assertEquals("اريد", OfflinePhrasebook.translate("می‌خواهم", false))
        assertEquals("اريد", OfflinePhrasebook.translate("می خواهم", false))
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی‌دانم", false))
        assertEquals("ما ادري", OfflinePhrasebook.translate("نمی دانم", false))
    }

    @Test
    fun coversDirectionsAndGettingAround() {
        assertEquals("خانه کجاست؟", OfflinePhrasebook.translate("وين البيت؟", true))
        assertEquals("می‌خواهم بروم", OfflinePhrasebook.translate("اريد اروح", true))
        assertEquals("چطور بروم؟", OfflinePhrasebook.translate("شلون اروح؟", true))
        assertEquals("وين البيت؟", OfflinePhrasebook.translate("خانه کجاست؟", false))
        assertEquals("اريد اروح", OfflinePhrasebook.translate("می‌خواهم بروم", false))
        assertEquals("شلون اروح؟", OfflinePhrasebook.translate("چطور بروم؟", false))
    }

    @Test
    fun coversShoppingAndMarketPhrasesInBothDirections() {
        assertEquals("بازار کجاست؟", OfflinePhrasebook.translate("وين السوق؟", true))
        assertEquals("می‌خواهم بخرم", OfflinePhrasebook.translate("اريد اشتري", true))
        assertEquals("وين السوق؟", OfflinePhrasebook.translate("بازار کجاست؟", false))
        assertEquals("اريد اشتري", OfflinePhrasebook.translate("می‌خواهم بخرم", false))
    }

    @Test
    fun coversBathroomAndWaitingPhrasesInBothDirections() {
        assertEquals("دستشویی کجاست؟", OfflinePhrasebook.translate("وين الحمام؟", true))
        assertEquals("کمی صبر کن", OfflinePhrasebook.translate("انتظر شوي", true))
        assertEquals("وين الحمام؟", OfflinePhrasebook.translate("دستشویی کجاست؟", false))
        assertEquals("انتظر شوي", OfflinePhrasebook.translate("کمی صبر کن", false))
    }

    @Test
    fun coversAdditionalPersianToIraqiPhrases() {
        assertEquals("شلونكم؟", OfflinePhrasebook.translate("حالتون چطوره؟", false))
        assertEquals("شخبارك؟", OfflinePhrasebook.translate("چه خبر؟", false))
        assertEquals("السلام عليكم", OfflinePhrasebook.translate("سلام علیکم", false))
        assertEquals("هسه", OfflinePhrasebook.translate("الان", false))
        assertEquals("باچر", OfflinePhrasebook.translate("فردا", false))
        assertEquals("زين", OfflinePhrasebook.translate("خوب", false))
        assertEquals("شكرا", OfflinePhrasebook.translate("ممنون", false))
    }

    @Test
    fun offlineSpeechSupportRequiresExactRegionalLocale() {
        assertTrue(
            SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("ar-IQ", "fa-IR"))
        )
        assertTrue(
            !SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("ar", "ar-SA"))
        )
        assertTrue(
            !SpeechLocaleSupport.containsExactLocale("fa-IR", listOf("fa"))
        )
    }

    @Test
    fun offlineSpeechLocaleMatchingIgnoresCaseButNotRegion() {
        assertTrue(
            SpeechLocaleSupport.containsExactLocale("fa-IR", listOf("FA-ir"))
        )
        assertTrue(
            !SpeechLocaleSupport.containsExactLocale("fa-IR", listOf("fa-AF"))
        )
    }
    @Test
    fun coversTravelAndEverydayNeedsInBothDirections() {
        assertEquals("حالت امروز چطوره؟", OfflinePhrasebook.translate("شلونك اليوم", true))
        assertEquals("من خسته‌ام", OfflinePhrasebook.translate("اني تعبان", true))
        assertEquals("گرسنه‌ام", OfflinePhrasebook.translate("اني جوعان", true))
        assertEquals("تشنه‌ام", OfflinePhrasebook.translate("اني عطشان", true))
        assertEquals("پول ندارم", OfflinePhrasebook.translate("ما عندي فلوس", true))
        assertEquals("می‌خواهم به فرودگاه بروم", OfflinePhrasebook.translate("اريد اروح للمطار", true))
        assertEquals("می‌تونی کمکم کنی؟", OfflinePhrasebook.translate("ممكن تساعدني", true))
        assertEquals("کمی بعد", OfflinePhrasebook.translate("بعد شوي", true))

        assertEquals("شلونك اليوم؟", OfflinePhrasebook.translate("حالت امروز چطوره؟", false))
        assertEquals("اني تعبان", OfflinePhrasebook.translate("من خسته‌ام", false))
        assertEquals("اني جوعان", OfflinePhrasebook.translate("گرسنه‌ام", false))
        assertEquals("اني عطشان", OfflinePhrasebook.translate("تشنه‌ام", false))
        assertEquals("ما عندي فلوس", OfflinePhrasebook.translate("پول ندارم", false))
        assertEquals("اريد اروح للمطار", OfflinePhrasebook.translate("می‌خواهم به فرودگاه بروم", false))
        assertEquals("ممكن تساعدني؟", OfflinePhrasebook.translate("می‌تونی کمکم کنی؟", false))
        assertEquals("بعد شوي", OfflinePhrasebook.translate("کمی بعد", false))
    }

    @Test
    fun coversHomeReassuranceWorkAndLearningPhrasesInBothDirections() {
        assertEquals("من خانه‌ام", OfflinePhrasebook.translate("اني بالبيت", true))
        assertEquals("نگران نباش", OfflinePhrasebook.translate("لا تخاف", true))
        assertEquals("نمی‌شه", OfflinePhrasebook.translate("ما يصير", true))
        assertEquals("کجا کار می‌کنی؟", OfflinePhrasebook.translate("وين تشتغل", true))
        assertEquals("می‌خواهم عربی یاد بگیرم", OfflinePhrasebook.translate("اريد اتعلم عربي", true))

        assertEquals("اني بالبيت", OfflinePhrasebook.translate("من خانه‌ام", false))
        assertEquals("لا تخاف", OfflinePhrasebook.translate("نگران نباش", false))
        assertEquals("ما يصير", OfflinePhrasebook.translate("نمی‌شه", false))
        assertEquals("وين تشتغل؟", OfflinePhrasebook.translate("کجا کار می‌کنی؟", false))
        assertEquals("اريد اتعلم عربي", OfflinePhrasebook.translate("می‌خواهم عربی یاد بگیرم", false))
    }

    @Test
    fun phrasebookEngineImplementsOfflineTranslationContract() {
        val engine: OfflineTranslationEngine = PhrasebookTranslationEngine
        assertEquals("حالت چطوره؟", engine.translate("شلونك", true))
        assertEquals("شلونك؟", engine.translate("حالت چطوره", false))
    }

    @Test
    fun phrasebookEngineKeepsUnknownPhraseWarning() {
        val engine: OfflineTranslationEngine = PhrasebookTranslationEngine
        assertTrue(engine.translate("عبارت آزمایشی ناشناخته", true)
            .startsWith("این عبارت در واژه‌نامه آزمایشی نیست"))
    }


    @Test
    fun coversPracticalHelpAndHealthcarePhrasesIraqiToPersian() {
        assertEquals("میشه تکرار کنی؟", OfflinePhrasebook.translate("ممكن تعيد؟", true))
        assertEquals("آروم‌تر صحبت کن", OfflinePhrasebook.translate("احچي شوي شوي", true))
        assertEquals("متوجه نشدم", OfflinePhrasebook.translate("ما فهمت", true))
        assertEquals("بیمارستان کجاست؟", OfflinePhrasebook.translate("وين المستشفى؟", true))
        assertEquals("نزدیک‌ترین داروخانه کجاست؟", OfflinePhrasebook.translate("وين اقرب صيدلية؟", true))
        assertEquals("وقت ملاقات دارم", OfflinePhrasebook.translate("عندي موعد", true))
    }

    @Test
    fun coversPracticalHelpAndHealthcarePhrasesPersianToIraqi() {
        assertEquals("ممكن تعيد؟", OfflinePhrasebook.translate("میشه تکرار کنی؟", false))
        assertEquals("احچي شوي شوي", OfflinePhrasebook.translate("آروم‌تر صحبت کن", false))
        assertEquals("ما فهمت", OfflinePhrasebook.translate("متوجه نشدم", false))
        assertEquals("وين المستشفى؟", OfflinePhrasebook.translate("بیمارستان کجاست؟", false))
        assertEquals("وين اقرب صيدلية؟", OfflinePhrasebook.translate("نزدیک‌ترین داروخانه کجاست؟", false))
        assertEquals("عندي موعد", OfflinePhrasebook.translate("وقت ملاقات دارم", false))
    }


    @Test
    fun coversIraqiStreetDirectionsAndDistanceInBothDirections() {
        assertEquals("به راست بپیچ", OfflinePhrasebook.translate("لف يمين", true))
        assertEquals("به چپ بپیچ", OfflinePhrasebook.translate("لف يسار", true))
        assertEquals("مستقیم برو", OfflinePhrasebook.translate("روح سيده", true))
        assertEquals("نزدیک", OfflinePhrasebook.translate("قريب", true))
        assertEquals("دور", OfflinePhrasebook.translate("بعيد", true))

        assertEquals("لف يمين", OfflinePhrasebook.translate("به راست بپیچ", false))
        assertEquals("لف يسار", OfflinePhrasebook.translate("به چپ بپیچ", false))
        assertEquals("روح سيده", OfflinePhrasebook.translate("مستقیم برو", false))
        assertEquals("قريب", OfflinePhrasebook.translate("نزدیک", false))
        assertEquals("بعيد", OfflinePhrasebook.translate("دور", false))
    }

    @Test
    fun coversAdditionalTaxiAndStreetNavigationPhrasesInBothDirections() {
        assertEquals("چقدر دوره؟", OfflinePhrasebook.translate("شكد بعيد؟", true))
        assertEquals("اینجا توقف کن", OfflinePhrasebook.translate("وقف هنا", true))
        assertEquals("سمت راست", OfflinePhrasebook.translate("على اليمين", true))
        assertEquals("سمت چپ", OfflinePhrasebook.translate("على اليسار", true))
        assertEquals("راه را بلد نیستم", OfflinePhrasebook.translate("ما اعرف الطريق", true))
        assertEquals("رسیدیم", OfflinePhrasebook.translate("وصلنا", true))
        assertEquals("می‌خواهم برگردم", OfflinePhrasebook.translate("اريد ارجع", true))
        assertEquals("در را باز کن", OfflinePhrasebook.translate("افتح الباب", true))

        assertEquals("شكد بعيد؟", OfflinePhrasebook.translate("چقدر دوره؟", false))
        assertEquals("وقف هنا", OfflinePhrasebook.translate("اینجا توقف کن", false))
        assertEquals("على اليمين", OfflinePhrasebook.translate("سمت راست", false))
        assertEquals("على اليسار", OfflinePhrasebook.translate("سمت چپ", false))
        assertEquals("ما اعرف الطريق", OfflinePhrasebook.translate("راه را بلد نیستم", false))
        assertEquals("وصلنا", OfflinePhrasebook.translate("رسیدیم", false))
        assertEquals("اريد ارجع", OfflinePhrasebook.translate("می‌خواهم برگردم", false))
        assertEquals("افتح الباب", OfflinePhrasebook.translate("در را باز کن", false))
    }



    @Test
    fun translatesCommonStandaloneIraqiWords() {
        assertEquals("من", OfflinePhrasebook.translate("اني", true))
        assertEquals("تو", OfflinePhrasebook.translate("انت", true))
        assertEquals("این", OfflinePhrasebook.translate("هذا", true))
        assertEquals("چه چیزی", OfflinePhrasebook.translate("شنو", true))
        assertEquals("خانه", OfflinePhrasebook.translate("بيت", true))
        assertEquals("بیمارستان", OfflinePhrasebook.translate("مستشفى", true))
        assertEquals("نان", OfflinePhrasebook.translate("خبز", true))
        assertEquals("گرسنه", OfflinePhrasebook.translate("جوعان", true))
        assertEquals("برو", OfflinePhrasebook.translate("روح", true))
    }

    @Test
    fun translatesCommonStandalonePersianWords() {
        assertEquals("اني", OfflinePhrasebook.translate("من", false))
        assertEquals("انت", OfflinePhrasebook.translate("تو", false))
        assertEquals("هذا", OfflinePhrasebook.translate("این", false))
        assertEquals("شنو", OfflinePhrasebook.translate("چه چیزی", false))
        assertEquals("بيت", OfflinePhrasebook.translate("خانه", false))
        assertEquals("مستشفى", OfflinePhrasebook.translate("بیمارستان", false))
        assertEquals("خبز", OfflinePhrasebook.translate("نان", false))
        assertEquals("جوعان", OfflinePhrasebook.translate("گرسنه", false))
        assertEquals("روح", OfflinePhrasebook.translate("برو", false))
    }


    @Test
    fun coversExpandedFamilyTimeAndShoppingVocabulary() {
        assertEquals("پدربزرگ", OfflinePhrasebook.translate("جد", true))
        assertEquals("دختر", OfflinePhrasebook.translate("بنت", true))
        assertEquals("هفته", OfflinePhrasebook.translate("اسبوع", true))
        assertEquals("ساعت", OfflinePhrasebook.translate("ساعة", true))
        assertEquals("قیمت", OfflinePhrasebook.translate("سعر", true))
        assertEquals("ارزان", OfflinePhrasebook.translate("رخيص", true))
        assertEquals("جد", OfflinePhrasebook.translate("پدربزرگ", false))
        assertEquals("اسبوع", OfflinePhrasebook.translate("هفته", false))
        assertEquals("سعر", OfflinePhrasebook.translate("قیمت", false))
    }

    @Test
    fun coversExpandedFoodAndWeatherVocabulary() {
        assertEquals("برنج", OfflinePhrasebook.translate("رز", true))
        assertEquals("گوشت", OfflinePhrasebook.translate("لحم", true))
        assertEquals("تخم‌مرغ", OfflinePhrasebook.translate("بيض", true))
        assertEquals("باران", OfflinePhrasebook.translate("مطر", true))
        assertEquals("سیب", OfflinePhrasebook.translate("تفاح", true))
        assertEquals("رز", OfflinePhrasebook.translate("برنج", false))
        assertEquals("لحم", OfflinePhrasebook.translate("گوشت", false))
        assertEquals("مطر", OfflinePhrasebook.translate("باران", false))
    }

    @Test
    fun coversExpandedColorsAndDescriptions() {
        assertEquals("سفید", OfflinePhrasebook.translate("ابيض", true))
        assertEquals("قرمز", OfflinePhrasebook.translate("احمر", true))
        assertEquals("سریع", OfflinePhrasebook.translate("سريع", true))
        assertEquals("آسان", OfflinePhrasebook.translate("سهل", true))
        assertEquals("تمیز", OfflinePhrasebook.translate("نظيف", true))
        assertEquals("ابيض", OfflinePhrasebook.translate("سفید", false))
        assertEquals("سريع", OfflinePhrasebook.translate("سریع", false))
        assertEquals("نظيف", OfflinePhrasebook.translate("تمیز", false))
    }


    @Test
    fun coversExpandedIraqiColloquialGreetingsAndResponses() {
        assertEquals("چه خبر؟", OfflinePhrasebook.translate("شكو ماكو", true))
        assertEquals("چیزی نیست", OfflinePhrasebook.translate("ماكو شي", true))
        assertEquals("دستت درد نکنه", OfflinePhrasebook.translate("عاشت ايدك", true))
        assertEquals("زنده باشی", OfflinePhrasebook.translate("الله يسلمك", true))
        assertEquals("تدلل", OfflinePhrasebook.translate("چشم", false))
        assertEquals("كل الهلا", OfflinePhrasebook.translate("خیلی خوش آمدی", false))
    }

    @Test
    fun coversExpandedIraqiEverydayRequestsAndResponses() {
        assertEquals("چی می‌خوای؟", OfflinePhrasebook.translate("شنو تريد", true))
        assertEquals("نمی‌تونم", OfflinePhrasebook.translate("ما أگدر", true))
        assertEquals("دارم صحبت می‌کنم", OfflinePhrasebook.translate("دا أحچي", true))
        assertEquals("هسه أجي", OfflinePhrasebook.translate("الان میام", false))
        assertEquals("يلا نمشي", OfflinePhrasebook.translate("بیا بریم", false))
        assertEquals("دير بالك", OfflinePhrasebook.translate("مواظب باش", false))
    }

    @Test
    fun coversColloquialShoppingAndFoodRequests() {
        assertEquals("آب می‌خوام", OfflinePhrasebook.translate("أريد مي", true))
        assertEquals("صورتحساب لطفاً", OfflinePhrasebook.translate("الحساب لو سمحت", true))
        assertEquals("خیلی گرونه", OfflinePhrasebook.translate("غالي هواية", true))
        assertEquals("أريد أكل", OfflinePhrasebook.translate("غذا می‌خوام", false))
    }

}
