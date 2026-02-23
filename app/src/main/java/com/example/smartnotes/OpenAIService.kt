package com.example.smartnotes

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

interface OpenAIService {
    suspend fun createResponse(
        authorization: String,
        request: ResponsesRequest
    ): ResponsesResponse
}

data class ResponsesRequest(
    val model: String,
    val input: List<OpenAIMessage>,
    val tools: List<OpenAITool>? = null,
    val temperature: Double? = null
)

data class OpenAIMessage(
    val role: String? = null,
    val content: String? = null,
    val type: String? = null,
    val call_id: String? = null,
    val output: String? = null,
    val name: String? = null,
    val arguments: String? = null
)

data class OpenAITool(
    val type: String,
    val name: String,
    val description: String,
    val parameters: OpenAIJsonSchema
)

data class OpenAIJsonSchema(
    val type: String,
    val properties: Map<String, OpenAIJsonSchemaProperty>,
    val required: List<String>
)

data class OpenAIJsonSchemaProperty(
    val type: String,
    val description: String
)

data class ResponsesResponse(
    val output: List<ResponseOutputItem>
)

data class ResponseOutputItem(
    val type: String,
    val role: String? = null,
    val content: List<ResponseMessageContent>? = null,
    val name: String? = null,
    val call_id: String? = null,
    val arguments: String? = null
)

data class ResponseMessageContent(
    val type: String,
    val text: String? = null
)

// JSON Conversion Helpers
fun OpenAIMessage.toJson(): JSONObject {
    val json = JSONObject()
    role?.let { json.put("role", it) }
    content?.let { json.put("content", it) }
    type?.let { json.put("type", it) }
    call_id?.let { json.put("call_id", it) }
    output?.let { json.put("output", it) }
    name?.let { json.put("name", it) }
    arguments?.let { json.put("arguments", it) }
    return json
}

fun JSONObject.toOpenAIMessage(): OpenAIMessage {
    return OpenAIMessage(
        role = optString("role").takeIf { !it.isEmpty() },
        content = optString("content").takeIf { !it.isEmpty() },
        type = optString("type").takeIf { !it.isEmpty() },
        call_id = optString("call_id").takeIf { !it.isEmpty() },
        output = optString("output").takeIf { !it.isEmpty() },
        name = optString("name").takeIf { !it.isEmpty() },
        arguments = optString("arguments").takeIf { !it.isEmpty() }
    )
}

fun OpenAIJsonSchemaProperty.toJson(): JSONObject {
    val json = JSONObject()
    json.put("type", type)
    json.put("description", description)
    return json
}

fun JSONObject.toOpenAIJsonSchemaProperty(): OpenAIJsonSchemaProperty {
    return OpenAIJsonSchemaProperty(
        type = getString("type"),
        description = getString("description")
    )
}

fun OpenAIJsonSchema.toJson(): JSONObject {
    val json = JSONObject()
    json.put("type", type)
    val propertiesJson = JSONObject()
    properties.forEach { (key, value) ->
        propertiesJson.put(key, value.toJson())
    }
    json.put("properties", propertiesJson)
    val requiredArray = JSONArray()
    required.forEach { requiredArray.put(it) }
    json.put("required", requiredArray)
    return json
}

fun JSONObject.toOpenAIJsonSchema(): OpenAIJsonSchema {
    val propertiesMap = mutableMapOf<String, OpenAIJsonSchemaProperty>()
    val propertiesJson = getJSONObject("properties")
    propertiesJson.keys().forEach { key ->
        propertiesMap[key] = propertiesJson.getJSONObject(key).toOpenAIJsonSchemaProperty()
    }
    val requiredList = mutableListOf<String>()
    val requiredArray = getJSONArray("required")
    for (i in 0 until requiredArray.length()) {
        requiredList.add(requiredArray.getString(i))
    }
    return OpenAIJsonSchema(
        type = getString("type"),
        properties = propertiesMap,
        required = requiredList
    )
}

fun OpenAITool.toJson(): JSONObject {
    val json = JSONObject()
    json.put("type", type)
    json.put("name", name)
    json.put("description", description)
    json.put("parameters", parameters.toJson())
    return json
}

fun JSONObject.toOpenAITool(): OpenAITool {
    return OpenAITool(
        type = getString("type"),
        name = getString("name"),
        description = getString("description"),
        parameters = getJSONObject("parameters").toOpenAIJsonSchema()
    )
}

fun ResponsesRequest.toJson(): JSONObject {
    val json = JSONObject()
    json.put("model", model)
    val inputArray = JSONArray()
    input.forEach { inputArray.put(it.toJson()) }
    json.put("input", inputArray)
    tools?.let {
        val toolsArray = JSONArray()
        it.forEach { toolsArray.put(it.toJson()) }
        json.put("tools", toolsArray)
    }
    temperature?.let { json.put("temperature", it) }
    return json
}

fun ResponseMessageContent.toJson(): JSONObject {
    val json = JSONObject()
    json.put("type", type)
    text?.let { json.put("text", it) }
    return json
}

fun JSONObject.toResponseMessageContent(): ResponseMessageContent {
    return ResponseMessageContent(
        type = getString("type"),
        text = optString("text").takeIf { !it.isEmpty() }
    )
}

fun ResponseOutputItem.toJson(): JSONObject {
    val json = JSONObject()
    json.put("type", type)
    role?.let { json.put("role", it) }
    content?.let {
        val contentArray = JSONArray()
        it.forEach { contentArray.put(it.toJson()) }
        json.put("content", contentArray)
    }
    name?.let { json.put("name", it) }
    call_id?.let { json.put("call_id", it) }
    arguments?.let { json.put("arguments", it) }
    return json
}

fun JSONObject.toResponseOutputItem(): ResponseOutputItem {
    val contentList = mutableListOf<ResponseMessageContent>()
    if (has("content")) {
        val contentArray = getJSONArray("content")
        for (i in 0 until contentArray.length()) {
            contentList.add(contentArray.getJSONObject(i).toResponseMessageContent())
        }
    }
    return ResponseOutputItem(
        type = getString("type"),
        role = optString("role").takeIf { !it.isEmpty() },
        content = contentList.takeIf { it.isNotEmpty() },
        name = optString("name").takeIf { !it.isEmpty() },
        call_id = optString("call_id").takeIf { !it.isEmpty() },
        arguments = optString("arguments").takeIf { !it.isEmpty() }
    )
}

fun ResponsesResponse.toJson(): JSONObject {
    val json = JSONObject()
    val outputArray = JSONArray()
    output.forEach { outputArray.put(it.toJson()) }
    json.put("output", outputArray)
    return json
}

fun JSONObject.toResponsesResponse(): ResponsesResponse {
    val outputList = mutableListOf<ResponseOutputItem>()
    val outputArray = getJSONArray("output")
    for (i in 0 until outputArray.length()) {
        outputList.add(outputArray.getJSONObject(i).toResponseOutputItem())
    }
    return ResponsesResponse(output = outputList)
}

// HttpURLConnection Implementation
class OpenAIServiceImpl : OpenAIService {
    private val baseUrl = "https://api.openai.com/"
    private val connectTimeout = TimeUnit.SECONDS.toMillis(10).toInt()
    private val readTimeout = TimeUnit.SECONDS.toMillis(40).toInt()

    override suspend fun createResponse(
        authorization: String,
        request: ResponsesRequest
    ): ResponsesResponse = withContext(Dispatchers.IO) {
        val url = URL(baseUrl + "v1/responses")
        val connection = url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.setRequestProperty("Authorization", authorization)
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = connectTimeout
            connection.readTimeout = readTimeout
            connection.doOutput = true

            // Write request body
            val requestJson = request.toJson()
            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(requestJson.toString())
                writer.flush()
            }

            // Read response
            val responseCode = connection.responseCode
            val responseBody = if (responseCode >= 200 && responseCode < 300) {
                BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                    reader.readText()
                }
            } else {
                val errorStream = connection.errorStream
                if (errorStream != null) {
                    BufferedReader(InputStreamReader(errorStream)).use { reader ->
                        reader.readText()
                    }
                } else {
                    "HTTP Error $responseCode: ${connection.responseMessage}"
                }
            }

            if (responseCode >= 200 && responseCode < 300) {
                val responseJson = JSONObject(responseBody)
                responseJson.toResponsesResponse()
            } else {
                throw HttpException(responseCode, responseBody)
            }
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            throw RuntimeException("Failed to create response: ${e.message}", e)
        } finally {
            connection.disconnect()
        }
    }
}

// Custom HTTP Exception
class HttpException(val code: Int, val body: String) : Exception("HTTP $code: $body")
