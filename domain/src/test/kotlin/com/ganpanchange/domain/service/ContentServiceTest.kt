package com.ganpanchange.domain.service

import com.ganpanchange.domain.fake.FakeContentSource
import com.ganpanchange.domain.fake.FakePhotoCatalog
import com.ganpanchange.domain.model.Photo
import com.ganpanchange.domain.model.SignId
import com.ganpanchange.domain.port.ContentLoad
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Loading the card data at start-up (PRD §3.3 SCR-90, design §3.3). */
class ContentServiceTest {

    private val photo = Photo("photos/ai/sikdang.jpg", isAi = true)

    @Test fun `처음에는 로딩 중`() {
        val service = ContentService(FakeContentSource(), FakePhotoCatalog())
        assertEquals(ContentState.Loading, service.state.value)
    }

    @Test fun `읽으면 준비 상태가 되고 사진이 카드에 붙는다`() = runTest {
        val service = ContentService(FakeContentSource(), FakePhotoCatalog(mapOf(SignId("sikdang") to listOf(photo))))

        val state = assertIs<ContentState.Ready>(service.load())

        assertEquals(3, state.content.signs.size)
        assertEquals(listOf(photo), state.content.photosOf(SignId("sikdang")))
        assertEquals(emptyList(), state.content.photosOf(SignId("kape")))
        assertEquals(state, service.state.value)
    }

    @Test fun `콘텐츠를 못 읽으면 실패 상태 (SCR-90)`() = runTest {
        val service = ContentService(FakeContentSource.failing("bad json"), FakePhotoCatalog())

        val state = assertIs<ContentState.Failed>(service.load())

        assertEquals("bad json", state.reason)
        assertEquals(state, service.state.value)
    }

    @Test fun `다시 시도하면 다시 읽는다`() = runTest {
        val source = FakeContentSource.failing()
        val service = ContentService(source, FakePhotoCatalog())
        service.load()

        source.result = ContentLoad.Loaded(com.ganpanchange.domain.fake.TestContent.valid(), emptyList())
        assertIs<ContentState.Ready>(service.load())
        assertEquals(2, source.loads)
    }

    @Test fun `건너뛴 항목 목록을 전달한다`() = runTest {
        val source = FakeContentSource(ContentLoad.Loaded(com.ganpanchange.domain.fake.TestContent.valid(), listOf("sign x: bad id")))
        val state = assertIs<ContentState.Ready>(ContentService(source, FakePhotoCatalog()).load())
        assertEquals(listOf("sign x: bad id"), state.skipped)
    }
}
