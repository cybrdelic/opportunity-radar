package com.cybrdelic.opportunity;

import java.util.Locale;

/**
 * Pure, stateless Software Engineer IC title classification & tech-aggregator gate.
 * Extracted from MainActivity to keep filtering rules deterministic, auditable,
 * and shared identically between live crawlers, disk cache loading, and feed filtering.
 */
final class TitleFilter {

    private static final String[] BAD_TITLES = {
        "director", "vice president", " vp ", "head of", "chief ", " cto ", " cio ", " ciso ", " cfo ", " ceo ",
        "manager", "supervisor", "superintendent", "president", "partner", "counsel", "attorney", "lawyer", "paralegal",
        "trainer", "annotat", "rater", "evaluator", "language specialist", "linguist", "translat", "interpret",
        "data entry", "loss prevention", "asset protection", "security guard", "security officer", "physical security",
        "recruiter", "recruiting", "talent acquisition", "human resources", " hr ", "people ops",
        "sales", "account executive", "account manager", "business development", "solutions consultant", "solutions architect",
        "customer success", "customer support", "technical support", "help desk", "helpdesk", "it support", "desktop support",
        "field service", "field engineer", "support engineer", "customer engineer", "solutions engineer", "sales engineer", "pre-sales", "presales",
        "technician", "mechanic", "electrician", "plumber", "machinist", "welder", "operator", "installer",
        "nurse", "therapist", "doctor", "physician", "pharmacist", "clinical", "medical", "dental", "healthcare",
        "accountant", "accounting", "bookkeeper", "payroll", "accounts payable", "accounts receivable", "finance", "financial", "auditor", "compliance", "underwriter", "actuary", "banker", "teller", "loan ",
        "marketing", "brand ", "communications", "public relations", "copywriter", "content ", "social media", "seo ", "growth ",
        "designer", " ux ", "ui/ux", "graphic", "illustrator", "animator", "video editor", "writer", "editor",
        "operations", "supply chain", "logistics", "warehouse", "driver", "delivery", "retail", "store ", "cashier", "barista", "chef", "cook", "janitor", "custodian",
        "intern ", "internship", "co-op", "student", "fellowship", "apprentice",
        "coordinator", "assistant", "specialist", "representative", "clerk", "administrator", "receptionist", "concierge", "dispatcher",
        "business analyst", "financial analyst", "data analyst", "security analyst", "operations analyst", "systems analyst", "qa analyst", "risk analyst", "credit analyst", "analyst",
        "mechanical", "electrical", "civil ", "chemical", "industrial", "manufacturing", "structural", "aerospace", "propulsion", "avionics", "thermal", "optical", "packaging engineer", "process engineer", "quality engineer", "reliability engineer", "hardware", "silicon", "asic", "fpga", "pcb", "rf ", "validation", "test engineer", "quality assurance", " qa ", "manual qa",
        "scrum master", "agile coach", "product owner", "product manager", "program manager", "project manager", "release manager", "delivery manager", "business transformation", "consultant", "advisor", "instructor", "teacher", "professor", "coach"
    };

    private static final String[] GOOD_SWE_TITLES = {
        "software engineer", "software developer", " swe ", "(swe)", "software dev",
        "backend engineer", "back-end engineer", "backend developer", "back-end developer",
        "frontend engineer", "front-end engineer", "frontend developer", "front-end developer",
        "full stack engineer", "fullstack engineer", "full-stack engineer",
        "full stack developer", "fullstack developer", "full-stack developer",
        "full stack software", "fullstack software", "full-stack software",
        "mobile engineer", "ios engineer", "android engineer", "ios developer", "android developer",
        "web developer", "web engineer", "ui engineer", "product engineer",
        "platform engineer", "infrastructure engineer", "systems engineer", "distributed systems",
        "cloud engineer", "devops engineer", "site reliability", " sre ", "(sre)",
        "security engineer", "application security", "appsec engineer", "product security engineer",
        "ml engineer", "machine learning engineer", "ai engineer", "llm engineer",
        "data engineer", "analytics engineer", "embedded software", "firmware engineer",
        "compiler engineer", "graphics engineer", "robotics software", "perception engineer",
        "blockchain engineer", "protocol engineer", "kernel engineer", "application engineer",
        "systems developer", "programmer", "member of technical staff"
    };

    private TitleFilter() {}

    static boolean hasNonLatinScript(String s) {
        if (s == null) return false;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch > 0x024F && ch != 0x2013 && ch != 0x2014 && ch != 0x2019 && ch != 0x2022) {
                return true;
            }
        }
        return false;
    }

    /** Returns true if a gig title is NOT a genuine Software Engineering IC role. */
    static boolean isIrrelevantGigTitle(String rawTitle) {
        if (rawTitle == null) return true;
        String title = rawTitle.trim();
        if (title.isEmpty() || hasNonLatinScript(title)) return true;
        String t = " " + title.toLowerCase(Locale.US) + " ";
        for (String bad : BAD_TITLES) {
            if (t.contains(bad)) return true;
        }
        for (String good : GOOD_SWE_TITLES) {
            if (t.contains(good)) return false;
        }
        return true;
    }

    /** Fast gate used during open-market aggregator ingestion (Himalayas / Arbeitnow). */
    static boolean isTechTitle(String rawTitle) {
        return !isIrrelevantGigTitle(rawTitle);
    }
}
