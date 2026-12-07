package io.github.sidepelican.swiftandroid

import groovy.json.JsonSlurper
import org.gradle.api.GradleException
import org.gradle.process.ExecOperations
import java.io.ByteArrayOutputStream
import java.io.File

internal class AndroidNativeLibraries(
    private val execOperations: ExecOperations,
    ndkDirectory: File,
) {
    private val prebuiltDirectory = ndkDirectory.resolve("toolchains/llvm/prebuilt")
        .listFiles()?.singleOrNull { it.resolve("bin/llvm-readelf").canExecute() }
        ?: throw GradleException("Could not locate the NDK's llvm-readelf under $ndkDirectory.")
    private val readelf = prebuiltDirectory.resolve("bin/llvm-readelf")
    private val systemLibraries = ndkDirectory.resolve("meta/system_libs.json").let { file ->
        val metadata = JsonSlurper().parse(file) as? Map<*, *>
            ?: throw GradleException("Could not read the Android system library list from $file.")
        metadata.keys.filterIsInstance<String>().toSet()
    }

    fun collect(product: File, swiftRuntimeDirectory: File, ndkTriple: String): List<File> {
        val ndkLibraries = prebuiltDirectory.resolve("sysroot/usr/lib/$ndkTriple")
        val fallbackDirectories = listOf(product.parentFile, swiftRuntimeDirectory, ndkLibraries)
        val productElf = inspect(product)
        val pending = ArrayDeque<File>().apply { add(product) }
        val libraries = linkedMapOf(product.name to product)

        while (pending.isNotEmpty()) {
            val library = pending.removeFirst()
            val elf = if (library == product) productElf else inspect(library)
            if (elf.machine != productElf.machine) {
                throw GradleException(
                    "Native library $library for $ndkTriple has ELF machine '${elf.machine}', expected '${productElf.machine}'."
                )
            }

            val runPaths = elf.searchPaths.map { path ->
                File(path.replace($$"${ORIGIN}", library.parent).replace($$"$ORIGIN", library.parent))
            }.filter { it.isAbsolute }
            val searchDirectories = (runPaths + library.parentFile + fallbackDirectories).distinct()
            for (name in elf.needed) {
                if (File(name).name != name || name == "." || name == "..") {
                    throw GradleException("Invalid ELF dependency '$name' required by $library for $ndkTriple.")
                }
                if (name in systemLibraries || name in libraries) continue

                val dependency = searchDirectories.firstNotNullOfOrNull { directory ->
                    directory.resolve(name).takeIf { it.isFile }
                } ?: throw GradleException(
                    "Native dependency '$name' required by $library for $ndkTriple was not found. " +
                            "Searched ${searchDirectories.joinToString()}."
                )
                libraries[name] = dependency
                pending.addLast(dependency)
            }
        }
        return libraries.values.toList()
    }

    private fun inspect(library: File): Elf {
        val output = ByteArrayOutputStream()
        execOperations.exec {
            commandLine(readelf.absolutePath, "--file-header", "--dynamic", "--wide", library.absolutePath)
            environment("LC_ALL", "C")
            standardOutput = output
        }
        val contents = output.toString(Charsets.UTF_8)
        val machine = ELF_MACHINE.find(contents)?.groupValues?.get(1)?.trim()
            ?: throw GradleException("llvm-readelf did not report an ELF machine for $library.")
        val searchPath = ELF_RUNPATH.find(contents) ?: ELF_RPATH.find(contents)
        return Elf(
            machine,
            ELF_NEEDED.findAll(contents).map { it.groupValues[1] }.toList(),
            searchPath?.groupValues?.get(1)?.split(':').orEmpty(),
        )
    }

    private data class Elf(val machine: String, val needed: List<String>, val searchPaths: List<String>)

    private companion object {
        val ELF_MACHINE = Regex("""(?m)^[ \t]*Machine:[ \t]*(.+)$""")
        val ELF_NEEDED = Regex("""\(NEEDED\)[ \t]+Shared library: \[([^\]\r\n]+)\]""")
        val ELF_RUNPATH = Regex("""\(RUNPATH\)[ \t]+Library runpath: \[([^\]\r\n]*)\]""")
        val ELF_RPATH = Regex("""\(RPATH\)[ \t]+Library rpath: \[([^\]\r\n]*)\]""")
    }
}
