package ru.nyxsed.postscan.core.data.mapper

import com.google.gson.Gson
import org.junit.jupiter.api.Test
import ru.nyxsed.postscan.core.data.models.response.likes.ExecuteResponse
import ru.nyxsed.postscan.core.domain.models.LikeTarget
import ru.nyxsed.postscan.core.domain.models.VkApiException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LikesExecuteMapperTest {

    private fun parse(json: String) = Gson().fromJson(json, ExecuteResponse::class.java)

    @Test
    fun `should build a script with a call for every target`() {
        val code = LikesExecuteMapper.buildCode(
            listOf(LikeTarget("photo", -1, 2), LikeTarget("video", 3, 4))
        )

        assertEquals(
            """return [API.likes.isLiked({"type":"photo","owner_id":-1,"item_id":2}),""" +
                    """API.likes.isLiked({"type":"video","owner_id":3,"item_id":4})];""",
            code
        )
    }

    @Test
    fun `should treat failed calls as unknown`() {
        val response = parse(
            """{"response":[{"liked":1,"copied":0},false,{"liked":0,"copied":0}],
                "execute_errors":[{"method":"likes.isLiked","error_code":15,"error_msg":"Access denied"}]}"""
        )

        val batch = LikesExecuteMapper.mapResponse(response, 3)

        assertEquals(listOf(true, null, false), batch.liked)
        assertEquals(listOf(15), batch.errorCodes)
    }

    @Test
    fun `should throw the error of the whole request`() {
        val response = parse("""{"error":{"error_code":6,"error_msg":"Too many requests per second"}}""")

        val error = assertFailsWith<VkApiException> { LikesExecuteMapper.mapResponse(response, 1) }

        assertEquals(6, error.code)
    }
}
