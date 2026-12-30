package com.mockmate.ai.core.hardware

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

data class ParsedResumeFile(
    val fileName: String,
    val fileType: String, // "pdf" or "docx"
    val bytes: ByteArray,
    val extractedText: String
)

object ResumeFileParser {

    private const val MAX_BYTES = 10L * 1024L * 1024L

    fun parseUri(context: Context, uri: Uri): Result<ParsedResumeFile> = runCatching {
        val resolver = context.contentResolver
        val fileName = resolveFileName(context, uri)
        val mime = resolver.getType(uri).orEmpty().lowercase()
        val ext = fileName.substringAfterLast('.', "").lowercase()

        val fileType = when {
            ext == "pdf" || mime.contains("pdf") -> "pdf"
            ext == "docx" || mime.contains("wordprocessingml") -> "docx"
            else -> throw IllegalArgumentException("Unsupported file type. Please select a PDF or DOCX resume.")
        }

        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read selected file.")

        if (bytes.isEmpty() || bytes.size > MAX_BYTES) {
            throw IllegalArgumentException("Resume must be between 1 byte and 10 MB.")
        }

        val extracted = when (fileType) {
            "pdf" -> extractPdfText(context, bytes)
            "docx" -> extractDocxText(bytes)
            else -> ""
        }.trim()

        if (extracted.length < 25) {
            throw IllegalStateException("Could not extract readable text from $fileName. Ensure it is not an image-only scan.")
        }

        ParsedResumeFile(
            fileName = fileName,
            fileType = fileType,
            bytes = bytes,
            extractedText = extracted
        )
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                return cursor.getString(idx) ?: "resume.pdf"
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "resume.pdf"
    }

    private fun extractPdfText(context: Context, bytes: ByteArray): String {
        PDFBoxResourceLoader.init(context.applicationContext)
        return PDDocument.load(ByteArrayInputStream(bytes)).use { document ->
            PDFTextStripper().getText(document)
        }
    }

    private fun extractDocxText(bytes: ByteArray): String {
        val builder = StringBuilder()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xmlBytes = zip.readBytes()
                    val factory = XmlPullParserFactory.newInstance()
                    val parser = factory.newPullParser()
                    parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                    var event = parser.eventType
                    while (event != XmlPullParser.END_DOCUMENT) {
                        when (event) {
                            XmlPullParser.TEXT -> builder.append(parser.text)
                            XmlPullParser.END_TAG -> {
                                if (parser.name == "p" || parser.name == "tr") {
                                    builder.append('\n')
                                } else if (parser.name == "tab") {
                                    builder.append(' ')
                                }
                            }
                        }
                        event = parser.next()
                    }
                    break
                }
                entry = zip.nextEntry
            }
        }
        return builder.toString()
    }
}
