package com.cybrdelic.opportunity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic On-Device Resume Parser, ATS Readiness Auditor, and AI-Detector / Humanizer Engine.
 * Evaluates formatting hygiene, section structure, quantified impact, market/job keyword fit,
 * and LLM phrasing entropy (cliche density, sentence burstiness, repetitive stems).
 */
final class ProfileEngine {
    private ProfileEngine() {}

    static final class CheckItem {
        final String title;
        final String status; // "PASS", "WARN", "FAIL"
        final String summary;
        final String detail;
        CheckItem(String title, String status, String summary, String detail) {
            this.title = title; this.status = status; this.summary = summary; this.detail = detail;
        }
    }

    static final class AuditResult {
        int atsScore;
        int humanScore;
        int aiRiskPct;
        int wordCount;
        int bulletCount;
        int metricBulletCount;
        int metricPct;
        float burstinessCv;
        final List<CheckItem> atsChecks = new ArrayList<>();
        final List<CheckItem> aiChecks = new ArrayList<>();
        final List<String> matchedKeywords = new ArrayList<>();
        final List<String> missingKeywords = new ArrayList<>();
        final List<String> aiClichesFound = new ArrayList<>();
        final List<String> strongVerbsFound = new ArrayList<>();
    }

    static final class ResumeSection {
        final String heading;
        final List<String> lines = new ArrayList<>();
        ResumeSection(String heading) { this.heading = heading; }
    }

    private static final Pattern RX_METRIC = Pattern.compile("(\\d+(?:\\.\\d+)?\\s*%|\\$\\s*\\d+[kKmMbB]?|\\b\\d+[kKmMbBxX+]\\b|\\b\\d+(?:\\.\\d+)?\\s*(?:ms|s|sec|secs|hrs?|days?|x|users|rps|qps|req/s|tb|gb|mb|services|repos|engineers|teams|clients)\\b)");
    private static final Pattern RX_EMAIL = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern RX_PHONE = Pattern.compile("(?:\\+?1[\\s.-]?)?\\(?\\d{3}\\)?[\\s.-]?\\d{3}[\\s.-]?\\d{4}");

    private static final String[] STRONG_VERBS = {
        "architected", "built", "shipped", "designed", "reduced", "cut", "scaled", "migrated",
        "automated", "implemented", "refactored", "optimized", "launched", "authored", "owned",
        "improved", "eliminated", "Debugged".toLowerCase(Locale.US), "profiled", "integrated",
        "deployed", "led", "mentored", "hardened", "Engineered".toLowerCase(Locale.US)
    };

    private static final String[] AI_CLICHES = {
        "spearheaded", "orchestrated", "synergized", "synergy", "leveraged", "utilizing", "utilized",
        "cutting-edge", "cutting edge", "passionate", "results-driven", "detail-oriented",
        "dynamic environment", "fast-paced environment", "cross-functional stakeholders",
        "fostered", "garnered", "testament", "tapestry", "delved", "pivotal role",
        "seamlessly", "seamless integration", "robust and scalable", "robust scalable",
        "end-to-end ownership", "revolutionized", "catalyzed", "masterminded",
        "holistic approach", "paradigm", "elevated", "bolstered", "adept at",
        "proven track record", "thought leadership", "innovative solutions", "best-in-class"
    };

    private static final String[] MARKET_KEYWORDS = {
        "typescript", "react", "python", "java", "go", "golang", "rust", "c++", "node",
        "sql", "postgres", "postgresql", "redis", "kafka", "aws", "gcp", "kubernetes",
        "docker", "terraform", "graphql", "rest", "microservices", "distributed systems",
        "ci/cd", "git", "linux", "llm", "ai", "ml", "pytorch", "next.js", "tailwind"
    };

    static String normalizeGithubUrl(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        if (t.isEmpty()) return "";
        if (t.startsWith("http://")) t = "https://" + t.substring(7);
        if (t.startsWith("https://")) return t;
        if (t.startsWith("github.com/")) return "https://" + t;
        t = t.replaceFirst("^@+", "");
        return "https://github.com/" + t;
    }

    static String normalizeLinkedinUrl(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        if (t.isEmpty()) return "";
        if (t.startsWith("http://")) t = "https://" + t.substring(7);
        if (t.startsWith("https://")) return t;
        if (t.contains("linkedin.com/")) return "https://" + t.replaceFirst("^/+", "");
        t = t.replaceFirst("^@+", "").replaceFirst("^in/", "");
        return "https://www.linkedin.com/in/" + t;
    }

    static String normalizeWebUrl(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        if (t.isEmpty()) return "";
        if (t.startsWith("http://")) return "https://" + t.substring(7);
        if (t.startsWith("https://")) return t;
        return "https://" + t;
    }

    static String sampleResumeTemplate(String name, String headline, int yoe, List<String> skills,
                                       String github, String linkedin, String email) {
        String n = (name == null || name.trim().isEmpty()) ? "Alex Rivera" : name.trim();
        String h = (headline == null || headline.trim().isEmpty()) ? "Senior Full-Stack Software Engineer" : headline.trim();
        String gh = github == null || github.trim().isEmpty() ? "github.com/alexrivera" : github.trim();
        String li = linkedin == null || linkedin.trim().isEmpty() ? "linkedin.com/in/alexrivera" : linkedin.trim();
        String em = email == null || email.trim().isEmpty() ? "alex@example.com" : email.trim();
        StringBuilder sk = new StringBuilder();
        if (skills != null && !skills.isEmpty()) {
            int max = Math.min(skills.size(), 14);
            for (int i = 0; i < max; i++) {
                if (i > 0) sk.append(", ");
                sk.append(skills.get(i));
            }
        } else {
            sk.append("TypeScript, React, Python, Rust, PostgreSQL, Node.js, AWS, Docker");
        }
        return n + " — " + h + "\n"
            + em + " | " + gh + " | " + li + "\n\n"
            + "SUMMARY\n"
            + "Full-stack software engineer with " + Math.max(2, yoe) + "+ years building low-latency web apps, APIs, and data pipelines. Shipped production systems handling 45M+ monthly requests with 99.98% uptime.\n\n"
            + "EXPERIENCE\n"
            + "Senior Software Engineer · Nimbus Cloud (2023 – Present)\n"
            + "- Built real-time TypeScript + React workspace editor serving 180k DAU, cutting p95 interaction latency from 140ms to 38ms.\n"
            + "- Migrated billing & auth workers from monolithic cron to Python + Postgres queues, reducing DB CPU load by 42% and saving $18k/mo on RDS.\n"
            + "- Added fine-grained RBAC audit pipeline indexing 12M events/day with sub-90ms query response.\n\n"
            + "Software Engineer · Relay Systems (2021 – 2023)\n"
            + "- Engineered automated CI/CD release bot and schema validator across 24 microservices, shrinking deploy rollbacks by 61%.\n"
            + "- Designed GraphQL + Node.js API gateway handling 3,400 req/s during peak traffic spikes with zero dropped webhooks.\n\n"
            + "SKILLS\n"
            + sk.toString() + "\n\n"
            + "EDUCATION\n"
            + "B.S. Computer Science · State University (2021)\n";
    }

    static List<ResumeSection> parseSections(String raw) {
        List<ResumeSection> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        ResumeSection cur = new ResumeSection("HEADER");
        out.add(cur);
        String[] rawLines = raw.replace("\r\n", "\n").split("\n");
        for (String line : rawLines) {
            String t = line.trim();
            if (t.isEmpty()) continue;
            if (isSectionHeading(t)) {
                cur = new ResumeSection(t.replace(":", "").toUpperCase(Locale.US));
                out.add(cur);
            } else {
                cur.lines.add(t);
            }
        }
        return out;
    }

    private static boolean isSectionHeading(String t) {
        String low = t.toLowerCase(Locale.US).replace(":", "").trim();
        if (low.length() > 36) return false;
        String[] known = {
            "summary", "about", "profile", "objective",
            "experience", "work experience", "employment", "career history",
            "skills", "technical skills", "technologies", "stack",
            "projects", "selected projects", "open source",
            "education", "certifications", "publications", "awards"
        };
        for (String k : known) if (k.equals(low)) return true;
        return t.equals(t.toUpperCase(Locale.US)) && t.length() >= 4 && t.length() <= 26 && t.matches("[A-Z &/]+");
    }

    static AuditResult audit(String resumeText, List<String> userSkills, String targetTitle, String targetDesc,
                             String githubUrl, String linkedinUrl, String email, boolean hasPdf, int pdfPages) {
        AuditResult r = new AuditResult();
        String txt = resumeText == null ? "" : resumeText.trim();
        String low = txt.toLowerCase(Locale.US);

        if (txt.isEmpty()) {
            r.atsChecks.add(new CheckItem("Resume Content", "FAIL", "No resume text loaded",
                "Paste your resume text or import a .txt/.pdf file to run ATS formatting, keyword, and AI-detection checks."));
            r.aiChecks.add(new CheckItem("Authenticity Baseline", "WARN", "Waiting for resume text",
                "Add your experience bullets to measure AI cliche density, burstiness variance, and phrasing repetition."));
            return r;
        }

        // 1. Word & Bullet Metrics
        String[] words = txt.split("\\s+");
        r.wordCount = words.length;
        String[] lines = txt.replace("\r\n", "\n").split("\n");
        List<Integer> sentenceLens = new ArrayList<>();
        Map<String, Integer> starterCounts = new LinkedHashMap<>();

        for (String ln : lines) {
            String t = ln.trim();
            if (t.isEmpty()) continue;
            boolean isBullet = t.startsWith("-") || t.startsWith("*") || t.startsWith("•") || t.startsWith("–");
            String cleanLine = t.replaceFirst("^[-*•–]+\\s*", "").trim();
            int wc = cleanLine.isEmpty() ? 0 : cleanLine.split("\\s+").length;
            if (isBullet || (wc >= 8 && wc <= 48 && !isSectionHeading(t))) {
                r.bulletCount++;
                if (RX_METRIC.matcher(cleanLine).find()) r.metricBulletCount++;
                sentenceLens.add(wc);
                String[] parts = cleanLine.toLowerCase(Locale.US).split("\\s+");
                if (parts.length >= 2) {
                    String stem = parts[0] + " " + parts[1];
                    starterCounts.put(stem, (starterCounts.containsKey(stem) ? starterCounts.get(stem) : 0) + 1);
                }
            }
        }
        r.metricPct = r.bulletCount > 0 ? Math.round((r.metricBulletCount * 100f) / r.bulletCount) : 0;

        // 2. Contact & Links Check
        boolean hasEmail = (email != null && RX_EMAIL.matcher(email).find()) || RX_EMAIL.matcher(txt).find();
        boolean hasGh = (githubUrl != null && githubUrl.toLowerCase(Locale.US).contains("github.com")) || low.contains("github.com/");
        boolean hasLi = (linkedinUrl != null && linkedinUrl.toLowerCase(Locale.US).contains("linkedin.com")) || low.contains("linkedin.com/");
        boolean hasPhone = RX_PHONE.matcher(txt).find();
        int contactPts = (hasEmail ? 6 : 0) + (hasGh ? 5 : 0) + (hasLi ? 5 : 0) + (hasPhone ? 2 : 0);
        r.atsChecks.add(new CheckItem("Contact & Profile Links",
            (hasEmail && hasGh && hasLi) ? "PASS" : (hasEmail ? "WARN" : "FAIL"),
            (hasEmail ? "Email ✓" : "No Email") + " · " + (hasGh ? "GitHub ✓" : "No GitHub") + " · " + (hasLi ? "LinkedIn ✓" : "No LinkedIn"),
            "ATS parsers expect plain-text email plus clickable GitHub/LinkedIn links in the header (avoid header tables or images)."));

        // 3. Standard Section Headings Check
        boolean hasExp = Pattern.compile("(?im)^(experience|work experience|employment|career)\\b").matcher(txt).find();
        boolean hasSk = Pattern.compile("(?im)^(skills|technical skills|technologies|stack)\\b").matcher(txt).find();
        boolean hasEdu = Pattern.compile("(?im)^(education|academic)\\b").matcher(txt).find();
        int secCnt = (hasExp ? 1 : 0) + (hasSk ? 1 : 0) + (hasEdu ? 1 : 0);
        int secPts = secCnt == 3 ? 16 : (secCnt == 2 ? 11 : 5);
        r.atsChecks.add(new CheckItem("ATS Section Structure",
            secCnt == 3 ? "PASS" : (secCnt >= 2 ? "WARN" : "FAIL"),
            secCnt + "/3 core headings (" + (hasExp ? "Experience✓ " : "Experience✗ ") + (hasSk ? "Skills✓ " : "Skills✗ ") + (hasEdu ? "Education✓" : "Education✗") + ")",
            "Standard uppercase labels (EXPERIENCE, SKILLS, EDUCATION) ensure Greenhouse, Lever, Ashby, and Workday auto-fill accurately."));

        // 4. Length & PDF Hygiene
        int lenPts;
        String lenSt;
        if (r.wordCount >= 320 && r.wordCount <= 850) { lenPts = 14; lenSt = "PASS"; }
        else if (r.wordCount >= 180 && r.wordCount <= 1150) { lenPts = 10; lenSt = "WARN"; }
        else { lenPts = 4; lenSt = "FAIL"; }
        String pdfNote = hasPdf ? (" · PDF " + pdfPages + (pdfPages == 1 ? " page ✓" : " pages")) : "";
        if (hasPdf && pdfPages > 2) lenPts = Math.max(3, lenPts - 3);
        r.atsChecks.add(new CheckItem("Length & Parser Density", lenSt,
            r.wordCount + " words · " + r.bulletCount + " bullets" + pdfNote,
            "Target 380–780 concise words across 1–2 pages. Single-column plain text without multi-column boxes parses highest in Workday & iCIMS."));

        // 5. Quantified Impact & Strong Verbs
        int impactPts = Math.min(24, Math.round(r.metricPct * 0.34f));
        Set<String> verbsHit = new LinkedHashSet<>();
        for (String v : STRONG_VERBS) {
            if (Pattern.compile("(?i)\\b" + Pattern.quote(v) + "\\b").matcher(low).find()) verbsHit.add(v);
        }
        r.strongVerbsFound.addAll(verbsHit);
        int verbPts = Math.min(10, verbsHit.size() * 2);
        r.atsChecks.add(new CheckItem("Quantified Impact & Metrics",
            r.metricPct >= 50 ? "PASS" : (r.metricPct >= 25 ? "WARN" : "FAIL"),
            r.metricBulletCount + "/" + Math.max(1, r.bulletCount) + " bullets quantified (" + r.metricPct + "%)",
            "Recruiters and ATS rankers favor measurable outcomes (latency ms, % reduction, scale users/req/s, revenue $). Found " + verbsHit.size() + " crisp action verbs."));

        // 6. Keyword Coverage vs Target Role or SWE Market
        List<String> targetSet = new ArrayList<>();
        String tHay = ((targetTitle == null ? "" : targetTitle) + " " + (targetDesc == null ? "" : targetDesc)).toLowerCase(Locale.US);
        boolean hasTargetJob = tHay.trim().length() > 30;
        if (hasTargetJob) {
            for (String kw : MARKET_KEYWORDS) {
                if (tHay.contains(kw)) targetSet.add(kw);
            }
        }
        if (targetSet.isEmpty()) {
            if (userSkills != null) {
                for (String s : userSkills) {
                    String sl = s.trim().toLowerCase(Locale.US);
                    if (sl.length() >= 2 && !targetSet.contains(sl)) targetSet.add(sl);
                }
            }
            for (String kw : new String[]{"typescript", "react", "python", "sql", "aws", "kubernetes", "docker"}) {
                if (!targetSet.contains(kw) && targetSet.size() < 16) targetSet.add(kw);
            }
        }
        for (String kw : targetSet) {
            if (low.contains(kw)) r.matchedKeywords.add(kw);
            else r.missingKeywords.add(kw);
        }
        int kwDenom = Math.max(1, targetSet.size());
        int kwPct = Math.round((r.matchedKeywords.size() * 100f) / kwDenom);
        int kwPts = Math.min(20, Math.round(kwPct * 0.22f));
        String scopeDesc = hasTargetJob ? targetTitle : "tracked skills & market stack";
        r.atsChecks.add(new CheckItem("Keyword Alignment (" + kwPct + "%)",
            kwPct >= 65 ? "PASS" : (kwPct >= 40 ? "WARN" : "FAIL"),
            r.matchedKeywords.size() + "/" + targetSet.size() + " keywords matched vs " + scopeDesc,
            r.missingKeywords.isEmpty() ? "Strong stack coverage across your target requirements."
                : ("Missing terms: " + joinComma(r.missingKeywords, 8))));

        r.atsScore = Math.max(12, Math.min(99, contactPts + secPts + lenPts + impactPts + verbPts + kwPts));

        // ---------------- AI DETECTOR & HUMAN AUTHENTICITY ENGINE ----------------
        int aiRisk = 12; // neutral baseline

        // A. AI Cliche Scan
        Set<String> clichesHit = new LinkedHashSet<>();
        for (String ph : AI_CLICHES) {
            if (low.contains(ph)) clichesHit.add(ph);
        }
        r.aiClichesFound.addAll(clichesHit);
        aiRisk += Math.min(44, clichesHit.size() * 8);
        r.aiChecks.add(new CheckItem("LLM Buzzword & Cliché Scan",
            clichesHit.isEmpty() ? "PASS" : (clichesHit.size() <= 2 ? "WARN" : "FAIL"),
            clichesHit.isEmpty() ? "0 synthetic AI clichés flagged" : (clichesHit.size() + " AI-typical phrases found"),
            clichesHit.isEmpty()
                ? "Clean technical phrasing free of ChatGPT resume buzzwords ('spearheaded', 'leveraged', 'orchestrated', 'synergized')."
                : ("Replace generic AI phrasing: " + joinComma(r.aiClichesFound, 6) + " — swap for concrete verbs like built, cut, scaled, migrated.")));

        // B. Sentence / Bullet Burstiness Variance
        float cv = 0f;
        if (sentenceLens.size() >= 3) {
            double sum = 0;
            for (int l : sentenceLens) sum += l;
            double mean = sum / sentenceLens.size();
            double sq = 0;
            for (int l : sentenceLens) sq += (l - mean) * (l - mean);
            double std = Math.sqrt(sq / sentenceLens.size());
            cv = mean > 0 ? (float) (std / mean) : 0f;
        }
        r.burstinessCv = cv;
        boolean lowBurst = sentenceLens.size() >= 4 && cv < 0.22f;
        if (lowBurst) aiRisk += 18;
        else if (cv >= 0.30f) aiRisk -= 4;
        r.aiChecks.add(new CheckItem("Cadence & Sentence Burstiness",
            cv >= 0.26f ? "PASS" : (cv >= 0.18f || sentenceLens.size() < 4 ? "WARN" : "FAIL"),
            String.format(Locale.US, "Variance CV %.2f across %d lines", cv, sentenceLens.size()),
            cv >= 0.26f
                ? "Natural human rhythm mixing punchy metric bullets with deeper engineering context."
                : "Bullets share very uniform word counts (AI detector red flag). Vary bullet lengths between 9 and 24 words."));

        // C. Repetitive Stem & Passive Responsibility Check
        int dupStems = 0;
        String topDupStem = "";
        int topDupCnt = 0;
        for (Map.Entry<String, Integer> e : starterCounts.entrySet()) {
            if (e.getValue() >= 2) {
                dupStems += (e.getValue() - 1);
                if (e.getValue() > topDupCnt) { topDupCnt = e.getValue(); topDupStem = e.getKey(); }
            }
        }
        boolean passive = low.contains("responsible for") || low.contains("duties included");
        if (dupStems >= 2) aiRisk += Math.min(18, dupStems * 5);
        if (passive) aiRisk += 8;
        r.aiChecks.add(new CheckItem("Stem Repetition & Active Voice",
            (dupStems <= 1 && !passive) ? "PASS" : "WARN",
            (dupStems > 0 ? (dupStems + " repeated opener(s) e.g. \"" + topDupStem + "\"") : "Distinct line openers ✓")
                + (passive ? " · Passive voice found" : ""),
            "Vary how bullets open and avoid passive phrases like 'Responsible for'. Anchor each opener directly in what you built or fixed."));

        // D. Concrete Specificity (numbers/tech vs filler ratio)
        int specificScore = Math.min(100, (r.metricPct / 2) + (verbsHit.size() * 6));
        if (specificScore < 35) aiRisk += 14;
        else if (specificScore >= 65) aiRisk -= 6;
        r.aiChecks.add(new CheckItem("Technical Specificity vs Generic Fluff",
            specificScore >= 55 ? "PASS" : (specificScore >= 35 ? "WARN" : "FAIL"),
            r.metricBulletCount + " grounded numeric outcomes · " + r.matchedKeywords.size() + " stack anchors",
            "Specific system names, protocols, p95 timings, and cost savings prove real engineering ownership to both human reviewers and AI detectors."));

        r.aiRiskPct = Math.max(4, Math.min(96, aiRisk));
        r.humanScore = 100 - r.aiRiskPct;
        return r;
    }

    private static String joinComma(List<String> items, int limit) {
        StringBuilder sb = new StringBuilder();
        int n = Math.min(items.size(), limit);
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(", ");
            sb.append(items.get(i));
        }
        if (items.size() > limit) sb.append("…");
        return sb.toString();
    }
}
