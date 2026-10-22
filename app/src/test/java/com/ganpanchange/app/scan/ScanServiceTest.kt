package com.ganpanchange.app.scan

import com.ganpanchange.app.adapter.content.AssetContentSource
import com.ganpanchange.app.testing.FileAssetLister
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.model.LanguageTag
import com.ganpanchange.domain.port.RecognitionResult
import com.ganpanchange.domain.port.ScanImage
import com.ganpanchange.domain.port.TextRecognizer
import com.ganpanchange.domain.port.Translator
import com.ganpanchange.domain.service.ContentService
import com.ganpanchange.domain.service.ScanReport
import com.ganpanchange.domain.service.ScanService
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** TC-SCAN-25~27: recognition failure, with and without the on-device translator. */
class ScanServiceTest {

    private object Photo : ScanImage
    private class FakeRecognizer(private val result: RecognitionResult) : TextRecognizer {
        override suspend fun read(image: ScanImage) = result
    }
    private class FakeTranslator(private val table: Map<String, String>) : Translator {
        override suspend fun translate(texts: List<String>, to: LanguageTag) = texts.mapNotNull { t -> table[t]?.let { t to it } }.toMap()
    }

    private suspend fun kotlinx.coroutines.test.TestScope.service(read: RecognitionResult, table: Map<String, String> = emptyMap()): ScanService {
        val cs = ContentService(AssetContentSource(FileAssetLister(), StandardTestDispatcher(testScheduler)), FakePhotoCatalog())
        cs.load()
        return ScanService(FakeRecognizer(read), FakeTranslator(table), cs)
    }

    @Test fun `SCAN-25 인식 실패면 못 찾음`() = runTest {
        assertEquals(ScanReport.NothingFound, service(RecognitionResult.Failed).translate(Photo, LanguageTag.ENGLISH))
    }

    @Test fun `SCAN-26 번역기가 있으면 그 밖 낱말에 번역`() = runTest {
        val r = assertIs<ScanReport.Found>(service(RecognitionResult.Lines(listOf("안녕하세요")), mapOf("안녕하세요" to "Hello")).translate(Photo, LanguageTag.ENGLISH))
        assertEquals("Hello", r.others.single().translation)
        assertEquals("annyeonghaseyo", r.others.single().romanization)
        assertTrue(r.translated)
    }

    @Test fun `SCAN-27 번역기가 없으면 로마자만`() = runTest {
        val r = assertIs<ScanReport.Found>(service(RecognitionResult.Lines(listOf("안녕하세요"))).translate(Photo, LanguageTag.ENGLISH))
        assertEquals(null, r.others.single().translation)
        assertFalse(r.translated)
    }

    @Test fun `카드와 사전 풀이를 함께 돌려준다`() = runTest {
        val r = assertIs<ScanReport.Found>(service(RecognitionResult.Lines(listOf("약국", "광양 시장"))).translate(Photo, LanguageTag.ENGLISH))
        assertEquals(listOf("yakguk"), r.hits.map { it.id.value })
        assertEquals("Gwangyang Market", r.others.single().translation)
        assertTrue(r.others.single().fromGlossary)
    }
}
