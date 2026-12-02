package com.example.side_plays.data

data class Project(
    val slug: String,
    val repoUrl: String,
    val liveUrl: String?,
    val name: String,
    val category: String,
    val number: String,
    val description: String,
    val stack: List<String>,
    val notes: String,
    val visual: String
)

object PortfolioData {
    val projects = listOf(
        Project(
            slug = "printora",
            repoUrl = "https://github.com/SandeepGupta639437/PrintOra",
            liveUrl = null,
            name = "Printora",
            category = "Multiplatform",
            number = "01",
            description = "A campus printing platform that brings file handoff, payment, and print-queue tracking into one clear flow.",
            stack = listOf("Kotlin Multiplatform", "Compose", "Ktor", "Koin", "FCM"),
            notes = "Built around Clean Architecture with MVI/MVVM patterns. The shared Compose design system keeps the experience consistent across platforms, while optimized API calls and state management reduce unnecessary recompositions.",
            visual = "printora"
        ),
        Project(
            slug = "society-management",
            repoUrl = "https://github.com/SandeepGupta639437/CSI-App-Admin-side-",
            liveUrl = null,
            name = "Society Management App",
            category = "Mobile",
            number = "02",
            description = "A resident-first app for community chat, announcements, events, and society ERP workflows.",
            stack = listOf("Kotlin", "Jetpack Compose", "Retrofit", "WebSocket", "FCM"),
            notes = "State-driven request triggers and caching reduced unnecessary API calls by 40%. WebSocket messaging and Firebase Cloud Messaging keep residents in sync with what is happening in their community.",
            visual = "society"
        ),
        Project(
            slug = "resumegen-ai",
            repoUrl = "https://github.com/SandeepGupta639437/Resume-Gen-AI",
            liveUrl = "https://resume-gen-ai-phi.vercel.app/login",
            name = "ResumeGen AI",
            category = "Web",
            number = "03",
            description = "An AI resume analyzer that turns a job description into practical, personalized next steps.",
            stack = listOf("React", "Node.js", "Express", "MongoDB", "JWT"),
            notes = "Compares a resume with a target role, surfaces skill gaps, and uses a generative AI API to suggest ATS-focused improvements and interview preparation. Includes authenticated REST APIs and secure file uploads.",
            visual = "resume"
        )
    )
}
