plugins {
    id("org.jlleitschuh.gradle.ktlint")
}

ktlint {
    version = "1.8.0"
}

// The Lint workflow runs ktlintCheck, so platform checks don't lint the same code again
afterEvaluate {
    tasks.matching { it.name == "check" }.configureEach {
        setDependsOn(dependsOn.filterNot { (it as? TaskProvider<*>)?.name?.startsWith("ktlint") == true })
    }
}

//dependencies {
//    //noinspection UseTomlInstead
//    ktlintRuleset("io.nlopez.compose.rules:ktlint:0.4.4")
//}
