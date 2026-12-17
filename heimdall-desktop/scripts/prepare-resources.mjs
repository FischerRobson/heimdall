// Puts what the app bundles in build/resources: heimdall-standalone's jar and a Java runtime
// cut down to the modules it uses (jlink), so users need no Java of their own.
// Needs a JDK 21+ (jdeps, jlink) and heimdall-standalone built first:
//   ./mvnw -pl heimdall-standalone -am package -DskipTests
import { execFileSync } from 'node:child_process'
import { copyFileSync, existsSync, mkdirSync, readdirSync, rmSync } from 'node:fs'
import { join } from 'node:path'

const root = new URL('..', import.meta.url).pathname.replace(/^\/([A-Z]:)/, '$1')
const target = join(root, '..', 'heimdall-standalone', 'target')
const out = join(root, 'build', 'resources')
const runner = existsSync(target) && readdirSync(target).find(f => f.endsWith('-runner.jar'))
if (!runner) {
  console.error('heimdall-standalone is not built: ./mvnw -pl heimdall-standalone -am package -DskipTests')
  process.exit(1)
}

rmSync(out, { recursive: true, force: true })
mkdirSync(out, { recursive: true })
const jar = join(out, 'heimdall-standalone.jar')
copyFileSync(join(target, runner), jar)

const javaHome = process.env.JAVA_HOME
const tool = name => (javaHome ? join(javaHome, 'bin', name) : name)

// what the code needs, plus what is only reached by name at runtime (attach, the JNDI RMI
// provider behind service:jmx:rmi URLs, JFR types, crypto for https)
const found = execFileSync(tool('jdeps'), ['--print-module-deps', '--ignore-missing-deps', '--multi-release', '21', jar], { encoding: 'utf8' }).trim()
const modules = new Set([...found.split(','), 'jdk.attach', 'jdk.management', 'java.management.rmi', 'jdk.naming.rmi',
  'jdk.naming.dns', 'jdk.crypto.ec', 'jdk.unsupported', 'jdk.jfr', 'jdk.zipfs', 'jdk.localedata'].filter(Boolean))

execFileSync(tool('jlink'), ['--add-modules', [...modules].join(','), '--strip-debug', '--no-header-files', '--no-man-pages',
  '--compress', 'zip-6', '--output', join(out, 'runtime')], { stdio: 'inherit' })
console.log(`build/resources: heimdall-standalone.jar and a runtime with ${modules.size} modules`)
