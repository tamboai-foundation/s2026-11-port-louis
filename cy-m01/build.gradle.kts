plugins { kotlin("jvm") version "2.1.0" }

repositories { mavenCentral() }
dependencies { testImplementation(kotlin("test")) }

val folders = listOf("shared") + (1..5).map { "exercice-$it" }
sourceSets {
    main { kotlin.setSrcDirs(emptyList<String>()) }
    test { kotlin.setSrcDirs(folders) }
}
tasks.test { useJUnitPlatform() }