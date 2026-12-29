package com.ailihaosi

import com.ailihaosi.data.local.ListSnapshotCache
import com.ailihaosi.data.model.AlhsPost
import com.ailihaosi.data.model.PostDto
import com.ailihaosi.data.model.StaticSeriesDto
import com.ailihaosi.data.model.TermRef
import com.ailihaosi.data.model.toDomain
import com.ailihaosi.data.repo.PostRepository
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotAndSeriesTest {
    private val gson = Gson()

    @Test
    fun snapshot_roundTripsViaConcreteClass() {
        val original = ListSnapshotCache.Snapshot(
            posts = listOf(
                AlhsPost(
                    id = 4824204952515L,
                    title = "测试标题",
                    authorId = 167971229258507L,
                    authorName = "唐艾",
                    tags = listOf(TermRef(id = 79L, name = "伪娘", slug = "wei-niang")),
                    series = listOf(TermRef(id = 1546L, name = "系列名", slug = "s"))
                )
            ),
            total = 2946,
            totalPages = 148,
            savedAtEpochMs = 123456L
        )
        val decoded = gson.fromJson(gson.toJson(original), ListSnapshotCache.Snapshot::class.java)
        assertEquals(2946, decoded.total)
        assertEquals(148, decoded.totalPages)
        assertEquals(1, decoded.posts.size)
        assertEquals(4824204952515L, decoded.posts[0].id)
        assertEquals("伪娘", decoded.posts[0].tags[0].name)
        assertEquals(1546L, decoded.posts[0].series[0].id)
    }

    @Test
    fun seriesKeys_handleLegacyAndAuthorSources() {
        val legacy = TermRef(id = 1546L, name = "legacy", slug = "legacy-slug", key = "legacy:1546", source = "legacy")
        assertEquals("legacy:1546", PostRepository.seriesStaticKey(legacy))
        assertEquals("1546", PostRepository.seriesQueryKey(legacy))

        val postEmbedded = TermRef(id = 1546L, name = "legacy", slug = "legacy-slug")
        assertEquals("legacy:1546", PostRepository.seriesStaticKey(postEmbedded))
        assertEquals("1546", PostRepository.seriesQueryKey(postEmbedded))

        val author = TermRef(id = 42L, name = "author", slug = "", key = "author:42", source = "author")
        assertEquals("author:42", PostRepository.seriesStaticKey(author))
        assertEquals("42", PostRepository.seriesQueryKey(author))

        val invalid = TermRef(id = 0L, name = "bad", slug = "fallback-slug")
        assertNull(PostRepository.seriesStaticKey(invalid))
        assertEquals("fallback-slug", PostRepository.seriesQueryKey(invalid))
    }

    @Test
    fun staticSeries_parsesLiveSchema() {
        val json = """
            {"schema":1,"key":"legacy:1546","name":"示例系列","source":"legacy","available":true,
             "chapters":[{"id":32034,"title":"第3章","chapter_order":1}]}
        """.trimIndent()
        val dto = gson.fromJson(json, StaticSeriesDto::class.java)
        assertEquals(1, dto.schema)
        assertTrue(dto.available)
        assertEquals("legacy:1546", dto.key)
        assertEquals(32034L, dto.chapters[0].id)
    }

    @Test
    fun postDto_emptyAuthorNameFallsBackToAuthorId() {
        val json = """{"id":50219,"title":"t","author":{"id":15427,"display_name":""}}"""
        val post = gson.fromJson(json, PostDto::class.java).toDomain()
        assertEquals("作者 #15427", post.authorName)
    }
}
