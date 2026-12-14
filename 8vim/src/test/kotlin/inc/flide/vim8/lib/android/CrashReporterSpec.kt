package inc.flide.vim8.lib.android

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import java.io.File
import java.nio.file.Files

class CrashReporterSpec : FunSpec({
    lateinit var dir: File
    lateinit var file: File
    lateinit var reporter: CrashReporter
    var originalHandler: Thread.UncaughtExceptionHandler? = null

    beforeTest {
        dir = Files.createTempDirectory("crash").toFile()
        file = File(dir, "last_crash.txt")
        reporter = CrashReporter(file) { "header" }
        originalHandler = Thread.getDefaultUncaughtExceptionHandler()
    }

    afterTest {
        Thread.setDefaultUncaughtExceptionHandler(originalHandler)
        dir.deleteRecursively()
    }

    test("no crash recorded yet") {
        reporter.lastCrash().shouldBeNull()
    }

    test("format contains header, thread and stack trace") {
        val report = reporter.format("main", IllegalStateException("boom"))
        report shouldStartWith "header\nThread: main\n\n"
        report shouldContain "java.lang.IllegalStateException: boom"
    }

    test("installed handler stores the crash and calls the previous handler") {
        var previousCalled = false
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> previousCalled = true }
        reporter.install()

        Thread.getDefaultUncaughtExceptionHandler()!!
            .uncaughtException(Thread.currentThread(), RuntimeException("crash"))

        previousCalled shouldBe true
        reporter.lastCrash().shouldNotBeNull() shouldContain "java.lang.RuntimeException: crash"
    }

    test("clear removes the stored crash") {
        file.writeText("old crash")
        reporter.clear()
        reporter.lastCrash().shouldBeNull()
    }
})
