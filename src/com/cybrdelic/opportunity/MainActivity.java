package com.cybrdelic.opportunity;

import android.app.Activity;
import android.animation.ValueAnimator;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Insets;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {
    private static final Pattern RX_ROLE_ACTION = Pattern.compile("(?i)\\b(you will|you'll|in this role|as an? |own |architect |design and build|build and scale|develop and maintain|implement |optimize |lead the |ship |debug |collaborate with engineers)\\b");
    private static final Pattern RX_MARKETING_FLUFF = Pattern.compile("(?i)(^at [a-z]|is the |is a |for more than a decade|trusted by|millions of|our mission|equal opportunity|affirmative action|about us|founded in|headquartered|raised an additional|series [a-f]|compensation:|salary range|pay range|benefits include|401\\(k\\)|reasonable accommodation|we're building the|we are building the)");
    private static final Pattern RX_EXCL_TRACK = Pattern.compile("(?i)\\b(infosec|devsecops|secops|cyber|penetration|pentest|vulnerability|threat|detection & response|hardware|asic|fpga|silicon|pcb|electrical|mechanical|aerospace|propulsion|avionics|instrumentation|controls engineer|mechatronics|manual qa|sdet|test engineer|verification|validation|sap|netsuite|erp|mulesoft|dynamics|it engineer|helpdesk|network engineer|field engineer|support engineer|documentation writer|technical writer|brand team|solutions|integration engineer|product safety|safety engineer|it systems|enterprise engineer|customer engineer|defense|clearance|iam engineer|business systems|enterprise applications|revenue strategy|technician|specialist|coordinator|administrator|admin|advisor|consultant|trainer|annotator|labeling|clinical|bio|chem|physic|manufacturing|factory|supply|logistics|compliance|audit|risk|privacy|trust|policy|patent|editorial|content|curriculum|instructor|coach|evangelist|advocate|cad|cnc|rf engineer|optical|thermal|structural|civil|environmental|industrial|process engineer|reliability engineer|installation|commissioning|analyst|data scientist)\\b");
    private static final Pattern RX_MGMT = Pattern.compile("\\b(director|head of|vp|vice president|chief|cto|ciso|cio|cpo|ceo|evp|svp|avp|general manager|manager|mgr|partner|president)\\b");
    private static final Pattern RX_FOREIGN_LOC = Pattern.compile("(?i)\\b(bangalore|bengaluru|hyderabad|pune|mumbai|chennai|gurugram|gurgaon|noida|india|poland|warsaw|krakow|germany|berlin|munich|france|paris|portugal|lisbon|spain|madrid|barcelona|united kingdom|london|romania|bulgaria|ukraine|serbia|brazil|mexico|argentina|colombia|philippines|vietnam|pakistan|israel|tel aviv|singapore|tokyo|sydney|melbourne)\\b");
    private boolean isForeignLocked(Lead l) {
        if (l == null || l.usExplicit) return false;
        if (l.foreignState >= 0) return l.foreignState == 1;
        String hay = (l.title == null ? "" : l.title) + " " + (l.meta == null ? "" : l.meta);
        boolean locked = RX_FOREIGN_LOC.matcher(hay).find();
        l.foreignState = locked ? 1 : 0;
        return locked;
    }
    private static final Pattern RX_INTERN = Pattern.compile("\\b(intern|internship|co-op|coop|new grad|new graduate|university grad|campus|apprentice|student|early career|junior|jr\\.?|entry[- ]level|associate|swe i)\\b");
    private static final Pattern RX_YOE_RANGE = Pattern.compile("(?i)(\\d{1,2})\\s*(?:-|to|–)\\s*(\\d{1,2})\\+?\\s*(?:years?|yrs?)\\s+(?:of\\s+)?(?:experience|exp|engineering|software|development|professional|building|developing|working|in\\b)");
    private static final Pattern RX_YOE_SINGLE = Pattern.compile("(?i)(?:minimum\\s+(?:of\\s+)?|at\\s+least\\s+|bs\\s*\\+\\s*)?(\\d{1,2})\\s*\\+?\\s*(?:years?|yrs?)\\s+(?:of\\s+)?(?:experience|exp|engineering|software|development|professional|building|developing|working|in\\b)");
    private static final Pattern RX_ANN_PCT = Pattern.compile("(?i)(?:up to\\s+)?(\\d{1,2}(?:\\.\\d)?)%\\s*(?:annual|performance|target|cash|discretionary)?\\s*bonus");
    private static final Pattern RX_ANN_DOL = Pattern.compile("(?i)\\$([0-9,]+(?:\\.\\d+)?)(k?)\\s*(?:annual|performance|target|cash)?\\s*bonus");
    private static final Pattern RX_SIGN_DOL = Pattern.compile("(?i)\\$([0-9,]+(?:\\.\\d+)?)(k?)\\s*(?:sign[- ]?on|signing)\\s*bonus");
    private static final Pattern RX_EQ_DOL = Pattern.compile("(?i)\\$([0-9,]+(?:\\.\\d+)?)(k?)\\s*(?:in\\s+)?(?:equity|rsu|rsus|stock options?|stock grant)");
    private static final Pattern RX_EQ_PCT = Pattern.compile("(?i)(\\d+(?:\\.\\d+)?%\\s*(?:-|to|–)?\\s*(?:\\d+(?:\\.\\d+)?%)?)\\s*(?:equity|stock options?|options?)");
    private static final Pattern RX_EQ_WORD = Pattern.compile("(?<![a-z])equity(?![a-z])");
    private static final Pattern RX_401K = Pattern.compile("(?i)(\\d{1,2}%\\s*401\\(?k\\)?\\s*match|401\\(?k\\)?\\s*match(?:ing)?\\s*(?:up to\\s+)?\\d{1,2}%)");
    private static final Pattern RX_NON_US_LOC = Pattern.compile(
        "\\b(india|bangalore|bengaluru|hyderabad|gurgaon|gurugram|pune|mumbai|delhi|israel|tel aviv|yokneam|"
        + "uk|united kingdom|london|dublin|ireland|germany|berlin|munich|france|paris|spain|madrid|barcelona|"
        + "netherlands|amsterdam|poland|warsaw|krakow|canada|toronto|vancouver|montreal|australia|sydney|"
        + "melbourne|singapore|japan|tokyo|korea|seoul|brazil|mexico|argentina|colombia|emea|apac|latam|sea|oce|"
        + "europe|switzerland|zurich|sweden|stockholm|czech|prague|romania|bucharest|taiwan|china|shanghai|beijing)\\b");
    private static final Pattern RX_US_LOC_HDR = Pattern.compile(
        "(?<![a-z])(us|u\\.s\\.|usa|u\\.s\\.a\\.|united states|us-only|us only|north america|"
        + "san francisco|new york|nyc|austin|seattle|boston|chicago|los angeles|denver|atlanta|miami|"
        + "palo alto|mountain view|menlo park|sunnyvale|san jose|redmond|bellevue)(?![a-z])"
        + "|,\\s*(ca|ny|tx|wa|ma|co|il|va|nc|ga|fl|pa|nj|oh|az|ut|or)\\b");
    private static final Pattern RX_LVL_PRINCIPAL = Pattern.compile("\\b(principal|distinguished|fellow)\\b");
    private static final Pattern RX_LVL_STAFF = Pattern.compile("\\b(staff|architect)\\b");
    private static final Pattern RX_LVL_SENIOR = Pattern.compile("\\b(senior|sr\\.?|lead|iv)\\b");
    private static final Pattern RX_NON_ENG_ROLE = Pattern.compile("\\b(product manager|program manager|project manager|product designer|ux designer|ui designer|ux research|graphic designer|account executive|client partner|partnerships|sales engineer|solutions? architect|solutions? engineer|pre-sales|presales|sales|gtm|go-to-market|marketing|ads ops|recruiter|recruiting|talent|people ops|people systems|human resources|hr|legal|counsel|attorney|finance|accounting|accountant|payroll|controller|customer success|customer support|support specialist|helpdesk|it support|tool admin|developer relations|developer engagement|operations supervisor|operations manager|business analyst|data analyst|supply chain|procurement|produktspezialist)\\b");
    private static final Pattern RX_TRK_AI = Pattern.compile("(?i)\\b(ai|ml|machine learning|llm|applied ai|research engineer|inference|genai)\\b");
    private static final Pattern RX_TRK_FULL = Pattern.compile("(?i)\\b(full[- ]?stack|product engineer|founding engineer)\\b");
    private static final Pattern RX_TRK_FE = Pattern.compile("(?i)\\b(front[- ]?end|ui engineer|web engineer|react|ios|android|mobile)\\b");
    private static final Pattern RX_FLAG_5D = Pattern.compile("(?i)(?:5\\s*days|five days)\\s*(?:a|per)\\s*week\\s*(?:in[- ]?office|on[- ]?site)|on[- ]?site only|in[- ]?office only");
    private static final Pattern RX_FLAG_ONCALL = Pattern.compile("(?i)\\bon[- ]?call\\b|pagerduty");
    private static final Pattern RX_FLAG_CLEARANCE = Pattern.compile("(?i)active\\s+(?:ts/sci|top secret|secret)\\s+clearance|security clearance required|us citizenship required");
    private static final Pattern RX_FLAG_TRAVEL = Pattern.compile("(?i)(?:25|30|40|50)%\\s*travel|frequent travel");
    private static final Pattern RX_RT_LEGAL = Pattern.compile("(?i)\\b(?:drug\\s+screen|background\\s+check|condition\\s+of\\s+employment|reasonable\\s+accommodation|equal\\s+opportunity|e-verify|affirmative\\s+action|protected\\s+veteran|pay\\s+transparency|privacy\\s+policy|individual\\s+with\\s+disabilit)\\b");
    private static final Pattern RX_MONEY_TOKEN = Pattern.compile("(?<![a-zA-Z])([0-9][0-9,]*(?:\\.\\d+)?)\\s*([kKmM]?)(?!\\s*%)");
    private static final Pattern RX_MONEY_CANDIDATE = Pattern.compile(
        "(?i)(?:usd|eur|gbp)?\\s?[$€£]\\s?[0-9][0-9,]*(?:\\.\\d+)?\\s?[kKmM]?"
        + "\\s*(?:-|to|–|—)?\\s*[$€£]?\\s?[0-9,]*(?:\\.\\d+)?\\s?[kKmM]?"
        + "\\s*(?:/\\s*(?:hr|hour|year|yr|mo|month|wk|week)|per\\s+(?:hour|year|month|week))?");
    private static final Pattern RX_HAS_RANGE = Pattern.compile(".*(?:-|to|–|—).*");
    private static final Pattern RX_USD_CODE = Pattern.compile("(?i)(?:\\bUSD\\b|\\bUS\\$)");
    private static final Pattern RX_FOREIGN_CUR = Pattern.compile("(?i)(?:[€£₹¥₩]|\\b(?:EUR|GBP|CAD|AUD|CHF|INR|JPY|PLN|SEK|NOK|DKK|BRL|SGD|NZD|MXN|ZAR|KRW|HKD|CZK|HUF)\\b|C\\$|A\\$|R\\$)");
    private static final String[][] STACK_DICT = {
        {"react", "React"}, {"typescript", "TypeScript"}, {"next.js", "Next.js"},
        {"python", "Python"}, {"rust", "Rust"}, {"golang", "Go"}, {"node.js", "Node.js"},
        {"postgres", "Postgres"}, {"graphql", "GraphQL"}, {"kotlin", "Kotlin"},
        {"swift", "Swift"}, {"android", "Android"}, {"aws", "AWS"},
        {"kubernetes", "K8s"}, {"docker", "Docker"}, {"pytorch", "PyTorch"},
        {"llm", "LLM"}, {"webgpu", "WebGPU"}, {"c++", "C++"}, {"java", "Java"},
        {"redis", "Redis"}, {"django", "Django"}, {"terraform", "Terraform"}, {"sql", "SQL"}
    };
    private static final Pattern[] STACK_PATTERNS = new Pattern[STACK_DICT.length];
    static {
        for (int i = 0; i < STACK_DICT.length; i++) {
            String k = STACK_DICT[i][0];
            STACK_PATTERNS[i] = (k.contains(".") || k.contains("+")) ? null
                : Pattern.compile("(?<![a-z0-9])" + k + "(?![a-z0-9])");
        }
    }
    private final int[][] cachedQuartiles = new int[4][];
    private volatile boolean benchmarksDirty = true;
    // Dynamic Multi-Theme GI Atmosphere System (Abyss GI + Black GI + 5 Colored GI + Light GI)
    private static final String[][] GI_THEMES = {
        {"abyss_gi",   "Abyss",   "Abyss GI · Pitch-Black OLED + Whisper Rim"},
        {"black_gi",   "Black",   "Obsidian Charcoal · Neutral Studio GI"},
        {"cobalt_gi",  "Cobalt",  "Cobalt GI · Midnight + Sapphire Bounce"},
        {"emerald_gi", "Emerald", "Emerald GI · Obsidian + Aurora Jade"},
        {"amber_gi",   "Amber",   "Amber GI · Pitch Black + Aurum Sunshaft"},
        {"crimson_gi", "Crimson", "Crimson GI · Velvet + Ruby Bounce"},
        {"violet_gi",  "Violet",  "Violet GI · Cosmos + Ultraviolet"},
        {"light_gi",   "Light",   "Light GI · Limestone + Daylight Shaft"}
    };
    private String themeId = "cobalt_gi";
    private boolean lightMode = false;
    private int BG = 0xFF06080F;
    private int BG_TOP = 0xFF0B1020;
    private int PANEL = 0x7A141926;
    private int PANEL_HI = 0x991B2233;
    private int PANEL_2 = 0xB3222A3D;
    private int INK = 0xFFF8F6F2;
    private int ON_INK = 0xFF090A0F;
    private int MUTED = 0xFFB8C0CE;
    private int FAINT = 0xFF8A93A5;
    private int ACCENT = 0xFFE0E7FF;
    private int ACCENT_HI = 0xFFFFFFFF;
    private int CYAN = 0xFF60A5FA;
    private int EMERALD = 0xFF34D399;
    private int GOLD = 0xFFF5C469;
    private int COBALT = 0xFF818CF8;
    private int VIOLET = 0xFFC084FC;
    private int CORAL = 0xFFF87171;
    private int WARN = 0xFFF5C469;
    private int STROKE = 0x1EC7D2FE;
    private int STROKE_HI = 0x2EC7D2FE;
    private int BAR_TRACK = 0x16FFFFFF;
    private int BAR_DIM = 0xFF64748B;
    private int BAR_MID = 0xFF94A3B8;
    private int DESC_TEXT = 0xFFD4DAE6;
    private int STACK_TEXT = 0xFFB4BDD0;
    private int GIG = 0xFF34D399;
    private int OSS = 0xFF60A5FA;
    private int BUG = 0xFFF87171;
    private int THEME_PRIMARY = 0xFF818CF8;
    private int THEME_SECONDARY = 0xFF60A5FA;
    private int THEME_WARM = 0xFFF5C469;
    private int THEME_FRESH = 0xFF34D399;

    private String currentThemeDesc() {
        for (String[] t : GI_THEMES) if (t[0].equals(themeId)) return t[2];
        return GI_THEMES[1][2];
    }

    private void applyThemePalette() {
        lightMode = "light_gi".equals(themeId);
        if (lightMode) {
            BG = 0xFFFAF9F6;          // Warm Swiss Paper White
            BG_TOP = 0xFFF3F2EE;
            PANEL = 0xA8FFFFFF;
            PANEL_HI = 0xCCFAF8F3;
            PANEL_2 = 0xE0F0ECE3;
            INK = 0xFF09090B;         // Crisp Obsidian Ink
            ON_INK = 0xFFFAF9F6;      // White text on dark primary CTA
            MUTED = 0xFF3F3F46;
            FAINT = 0xFF52525B;
            ACCENT = 0xFF09090B;
            ACCENT_HI = 0xFF18181B;
            THEME_PRIMARY = 0xFF4F46E5;
            THEME_SECONDARY = 0xFF0284C7;
            THEME_WARM = 0xFFB45309;
            THEME_FRESH = 0xFF059669;
            CYAN = THEME_SECONDARY;
            EMERALD = THEME_FRESH;
            GOLD = THEME_WARM;
            COBALT = THEME_PRIMARY;
            VIOLET = 0xFF7C3AED;
            CORAL = 0xFFDC2626;
            WARN = THEME_WARM;
            STROKE = 0x18000000;
            STROKE_HI = 0x26000000;
            BAR_TRACK = 0x12000000;
            BAR_DIM = 0xFFA1A1AA;
            BAR_MID = 0xFF71717A;
            DESC_TEXT = 0xFF27272A;
            STACK_TEXT = 0xFF3F3F46;
            GIG = THEME_FRESH;
            OSS = THEME_SECONDARY;
            BUG = 0xFFDC2626;
        } else {
            BG = 0xFF06080F;
            BG_TOP = 0xFF0B1020;
            PANEL = 0x7A141926;
            PANEL_HI = 0x991B2233;
            PANEL_2 = 0xB3222A3D;
            INK = 0xFFF8F6F2;
            ON_INK = 0xFF090A0F;
            MUTED = 0xFFB8C0CE;
            FAINT = 0xFF8A93A5;
            ACCENT = 0xFFE0E7FF;
            ACCENT_HI = 0xFFFFFFFF;
            CORAL = 0xFFF87171;
            BAR_TRACK = 0x16FFFFFF;
            BAR_DIM = 0xFF64748B;
            BAR_MID = 0xFF94A3B8;
            DESC_TEXT = 0xFFD4DAE6;
            STACK_TEXT = 0xFFB4BDD0;
            BUG = 0xFFF87171;

            if ("abyss_gi".equals(themeId)) {
                BG = 0xFF000000;
                BG_TOP = 0xFF050505;
                PANEL = 0x7A0C0C0E;
                PANEL_HI = 0x99121215;
                PANEL_2 = 0xB319191D;
                THEME_PRIMARY = 0xFFD4D4D8;
                THEME_SECONDARY = 0xFF71717A;
                THEME_WARM = 0xFFE5C07B;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x16FFFFFF;
                STROKE_HI = 0x24FFFFFF;
            } else if ("black_gi".equals(themeId)) {
                BG = 0xFF0E0E12;
                BG_TOP = 0xFF1A1A20;
                PANEL = 0x881A1A20;
                PANEL_HI = 0xAA23232B;
                PANEL_2 = 0xCC2C2C36;
                MUTED = 0xFFC4C6CE;
                FAINT = 0xFF9497A3;
                THEME_PRIMARY = 0xFFF4F4F6;
                THEME_SECONDARY = 0xFFA1A1AA;
                THEME_WARM = 0xFFE8C684;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x1EFFFFFF;
                STROKE_HI = 0x30FFFFFF;
            } else if ("emerald_gi".equals(themeId)) {
                BG = 0xFF030B08;
                BG_TOP = 0xFF071611;
                THEME_PRIMARY = 0xFF34D399;
                THEME_SECONDARY = 0xFF2DD4BF;
                THEME_WARM = 0xFFF5C469;
                THEME_FRESH = 0xFF10B981;
                STROKE = 0x1E6EE7B7;
                STROKE_HI = 0x2E6EE7B7;
            } else if ("amber_gi".equals(themeId)) {
                BG = 0xFF0B0704;
                BG_TOP = 0xFF150E07;
                THEME_PRIMARY = 0xFFFBBF24;
                THEME_SECONDARY = 0xFFFB923C;
                THEME_WARM = 0xFFFDE68A;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x1EFDE68A;
                STROKE_HI = 0x2EFDE68A;
            } else if ("crimson_gi".equals(themeId)) {
                BG = 0xFF0B0408;
                BG_TOP = 0xFF170910;
                THEME_PRIMARY = 0xFFFB7185;
                THEME_SECONDARY = 0xFFF472B6;
                THEME_WARM = 0xFFF5C469;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x1EFDA4AF;
                STROKE_HI = 0x2EFDA4AF;
            } else if ("violet_gi".equals(themeId)) {
                BG = 0xFF080512;
                BG_TOP = 0xFF120B22;
                THEME_PRIMARY = 0xFFC084FC;
                THEME_SECONDARY = 0xFF38BDF8;
                THEME_WARM = 0xFFF5C469;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x1ED8B4FE;
                STROKE_HI = 0x2ED8B4FE;
            } else {
                // cobalt_gi default
                THEME_PRIMARY = 0xFF818CF8;
                THEME_SECONDARY = 0xFF60A5FA;
                THEME_WARM = 0xFFF5C469;
                THEME_FRESH = 0xFF34D399;
                STROKE = 0x1EC7D2FE;
                STROKE_HI = 0x2EC7D2FE;
            }
            COBALT = THEME_PRIMARY;
            CYAN = THEME_SECONDARY;
            GOLD = THEME_WARM;
            WARN = THEME_WARM;
            EMERALD = THEME_FRESH;
            VIOLET = 0xFFC084FC;
            GIG = THEME_FRESH;
            OSS = THEME_SECONDARY;
        }
        boolean mono = isNeutralMonoTheme();
        GlassSurfaceDrawable.setThemeSurface(BG_TOP, THEME_PRIMARY, mono);
        LiquidGlassEffect.setThemeColors(BG_TOP, THEME_PRIMARY, mono);
        InsightsChartViews.setThemePalette(THEME_PRIMARY, THEME_SECONDARY);
        if (navGlassLens != null) {
            navGlassLens.setOptics(16f, 16f, 16f, 16f, 15f, 18f, 4.0f, navGlassTintColor(), THEME_PRIMARY, lightMode);
        }
    }

    private int navGlassTintColor() {
        return lightMode ? 0xB8F6F7FA : Art.alpha(Art.mix(0xFF14151B, BG_TOP, 0.45f), 0x9C);
    }

    private boolean isNeutralMonoTheme() {
        return "abyss_gi".equals(themeId) || "black_gi".equals(themeId);
    }

    private int[] fullSheetGlassColors() {
        if (lightMode) return new int[]{0xA4F8FAFC, 0xC6EEF2F8};
        if ("abyss_gi".equals(themeId)) return new int[]{0x82060608, 0xAE020203};
        if ("black_gi".equals(themeId)) return new int[]{0x84141418, 0xB20B0B0F};
        return new int[]{Art.alpha(BG_TOP, 0x82), Art.alpha(BG, 0xB0)};
    }

    private int[] modalSheetGlassColors() {
        if (lightMode) return new int[]{0xF4FFFFFF, 0xFAF4F4F6};
        if ("abyss_gi".equals(themeId)) return new int[]{0xF20D0D10, 0xFA050507};
        if ("black_gi".equals(themeId)) return new int[]{0xF218191D, 0xFA101115};
        return new int[]{Art.alpha(BG_TOP, 0xF2), Art.alpha(BG, 0xFA)};
    }

    private int sheetScrimColor() {
        if (lightMode) return 0x1A0B0E17;
        return 0x2E000000;
    }
    private static final String DEFAULT_SKILLS =
        "software engineer,full-stack,frontend,react,typescript,python,rust,sql,"
        + "postgres,node,django,flask,celery,analytics,auth,rbac,ai,llm,tooling,"
        + "automation,webgpu,graphics";

    private static final int PAGE_SIZE = 60;
    private static final int CURRENT_YEAR = 2026;
    private int userStartYear = 2021; // SWE since 2021 -> 5 yrs experience
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService bgIo = Executors.newSingleThreadExecutor();
    private final ExecutorService refreshExec = Executors.newSingleThreadExecutor();
    private volatile ExecutorService activeFetchPool;
    private volatile ExecutorService activeEnrichPool;
    private volatile boolean destroyed;
    private final List<Lead> allLeads = new ArrayList<>();

    private RadarHaptics haptics;
    private RadarBackdropView backdrop;
    private int touchSlop;
    private int insetTop, insetBottom, insetLeft, insetRight;

    private FrameLayout rootShell;
    private LinearLayout contentRoot;
    private FrameLayout radarTabView;
    private FrameLayout viewedTabView;
    private FrameLayout savedTabView;
    private FrameLayout insightsTabView;
    private FrameLayout profileTabView;
    private FrameLayout sourcesTabView;
    private FrameLayout detailOverlay;
    private FrameLayout filtersOverlay;
    private FrameLayout skillsOverlay;
    private FrameLayout undoHost;
    private LinearLayout bottomNavBar;
    private FrameLayout floatingGlassNav;
    private FrameLayout glassSceneRoot;
    private final Map<String, View> navTabs = new LinkedHashMap<>();

    private LinearLayout feed;
    private android.widget.ListView feedListView;
    private FeedAdapter feedAdapter;
    private final List<Lead> renderedLeads = new ArrayList<>();    private TextView pullHint;
    private LinearLayout savedFeed;
    private LinearLayout viewedFeed;
    private LinearLayout savedStageRow;
    private LinearLayout insightsBody;
    private LinearLayout insightsLensRow;
    private View insightsLensThumb;
    private TextView insightsScopePill;
    private String insightsLens = "overview"; // "overview", "comp", "velocity", "market"
    private String prevInsightsLens = "overview";
    private LinearLayout sourcesBody;
    private ScrollView sourcesScrollView;
    private LinearLayout profileBody;
    private ScrollView profileScrollView;
    private LinearLayout profileLensRow;
    private View profileLensThumb;
    private TextView profileLensStatus;
    private String profileLens = "overview"; // "overview", "preview", "audit"
    private String profilePreviewMode = "editorial"; // "editorial", "pdf"
    private String profileName = "";
    private String profileHeadline = "";
    private String profileLocation = "";
    private String profileEmail = "";
    private String githubUrl = "";
    private String linkedinUrl = "";
    private String portfolioUrl = "";
    private String resumePdfName = "";
    private int resumePdfPages = 0;
    private int auditTargetIdx = -1;
    private final List<Lead> auditTargetPool = new ArrayList<>();
    private static final int REQUEST_IMPORT_RESUME = 902;
    private TextView status;    private TextView newBadge;
    private View refreshButton;
    private ImageView refreshIcon;
    private TextView skillsCountBadge;
    private EditText searchInput;
    private View searchClearBtn;
    private LinearLayout categoryChipRow;
    private TextView filterPillBtn;
    private LinearLayout activeFilterBar;
    private TextView feedCountLabel;
    private TextView feedSortLabel;
    private LinearLayout quickFilterRow;

    private final List<String> skillsList = new ArrayList<>();
    private String activeTab = "radar";
    private String filter = "foryou"; // "foryou" (default auto-5y SWE), "justposted", "bounty", "all", "seen"
    private final Set<String> expandedCompanies = new HashSet<>();
    private final List<FeedItem> renderedItems = new ArrayList<>();
    private static final class FeedItem {
        Lead lead;
        boolean isGroup;
        boolean isChild;
        String coKey;
        String coName;
        int count;
        int maxBase;
        int newCount;
        int topScore;
        String preview;
    }
    private String savedStageFilter = "all";
    private String searchQuery = "";
    private String sort = "recent";
    private int minPayFilter = 0;
    private boolean groupByCompany = false;
    private boolean hideSeniorRoles = false;
    private boolean hideSeen = false;
    private boolean paidOnly = false;
    private boolean coreSweOnly = true;    private boolean freshOnly = false;
    private boolean usOnlyFilter = false;
    private boolean remoteOnlyFilter = false;
    private boolean bonusEquityOnly = false;
    private boolean excludeBounties = true;
    private int maxAgeDays = 0;
    private String jobTypeFilter = "all"; // "all", "full", "part"
    private String levelFilter = "all";   // "all", "regular", "senior", "staff", "principal"
    private final java.util.concurrent.ConcurrentHashMap<String, android.graphics.Bitmap> logoCache = new java.util.concurrent.ConcurrentHashMap<>();
    private final Set<String> logoFailed = Collections.synchronizedSet(new HashSet<String>());
    private final ExecutorService logoPool = Executors.newFixedThreadPool(4);
    private String syncServerUrl = "http://127.0.0.1:4321";
    private String resumeText = "";
    private boolean alertsEnabled = true;
    private volatile String lastSyncLabel = "Not synced yet";
    private final java.util.concurrent.atomic.AtomicBoolean syncingNow = new java.util.concurrent.atomic.AtomicBoolean(false);
    private int renderLimit = PAGE_SIZE;
    private boolean loading;
    private int newCount = 0;

    private String insightsCacheKey = "";
    private int detailSlideDir = 0;
    private final android.graphics.Rect lastSourceRect = new android.graphics.Rect();
    private boolean hasSourceRect = false;
    private View activeFocusSheet;
    private View activeFiltersSheet;
    private View activeSkillsSheet;
    private View segThumb;
    private View navThumb;
    private View savedStageThumb;
    private FrameLayout mainTabStack;
    private LiquidGlassLensView navGlassLens;

    private volatile String activeDetailLeadId = "";
    private final Map<String, String> leadNotes = new LinkedHashMap<>();
    private final Set<String> detailFetched = Collections.synchronizedSet(new HashSet<String>());

    private SharedPreferences prefs;
    private Set<String> saved = new LinkedHashSet<>();
    private Set<String> hidden = new LinkedHashSet<>();
    private Set<String> seen = new LinkedHashSet<>();
    private Set<String> seenUrls = new LinkedHashSet<>();
    private Set<String> seenFilterSet = new LinkedHashSet<>();
    private Set<String> known = new LinkedHashSet<>();
    private final Map<String, String> leadStage = new LinkedHashMap<>();
    private final Set<String> enrichTried = Collections.synchronizedSet(new HashSet<String>());
    private Set<String> disabledSources = new HashSet<>();
    private List<String> customFeeds = new ArrayList<>();
    private final Map<String, String> sourceStatus = new LinkedHashMap<>();
    private final Runnable persistSeen = new Runnable() {
        public void run() { capAndSave("seen", seen, 5000); }
    };

    protected void onCreate(Bundle state) {
        super.onCreate(state);
        haptics = new RadarHaptics(this);
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        prefs = getSharedPreferences("opportunity-radar", MODE_PRIVATE);
        saved = new LinkedHashSet<>(prefs.getStringSet("saved", new HashSet<String>()));
        hidden = new LinkedHashSet<>(prefs.getStringSet("hidden", new HashSet<String>()));
        seen = new LinkedHashSet<>(prefs.getStringSet("seen", new HashSet<String>()));
        seenUrls = new LinkedHashSet<>(prefs.getStringSet("seenUrls", new HashSet<String>()));
        seenFilterSet = new LinkedHashSet<>(seen);
        known = new LinkedHashSet<>(prefs.getStringSet("known", new HashSet<String>()));
        disabledSources = new HashSet<>(prefs.getStringSet("disabledSources", new HashSet<String>()));
        customFeeds = new ArrayList<>(prefs.getStringSet("customFeeds", new HashSet<String>()));
        loadLeadStages();
        loadLeadNotes();
        sort = prefs.getString("sort", "recent");
        minPayFilter = prefs.getInt("minPayFilter", 0);
        paidOnly = prefs.getBoolean("paidOnly", false);
        freshOnly = prefs.getBoolean("freshOnly", false);
        hideSeen = prefs.getBoolean("hideSeen", true);
        coreSweOnly = prefs.getBoolean("coreSweOnly", true);
        if (!prefs.getBoolean("v32_viewed_migrated", false)) {
            hideSeen = true;
            seen.clear(); // start fresh with tap-to-view tracking so unread scrolled items stay in All
            seenFilterSet.clear();
            prefs.edit()
                .putBoolean("hideSeen", true)
                .putStringSet("seen", new HashSet<String>())
                .putBoolean("v32_viewed_migrated", true)
                .apply();
        }
        usOnlyFilter = prefs.getBoolean("usOnlyFilter", false);
        remoteOnlyFilter = prefs.getBoolean("remoteOnlyFilter", false);
        bonusEquityOnly = prefs.getBoolean("bonusEquityOnly", false);
        excludeBounties = prefs.getBoolean("excludeBounties", true);
        maxAgeDays = prefs.getInt("maxAgeDays", 0);
        groupByCompany = prefs.getBoolean("groupByCompany", false);
        jobTypeFilter = prefs.getString("jobTypeFilter", "all");
        levelFilter = prefs.getString("levelFilter", "all");
        syncServerUrl = prefs.getString("syncServerUrl", "http://127.0.0.1:4321");
        resumeText = prefs.getString("resumeText", "");
        profileName = prefs.getString("profileName", "");
        profileHeadline = prefs.getString("profileHeadline", "");
        profileLocation = prefs.getString("profileLocation", "United States · Remote");
        profileEmail = prefs.getString("profileEmail", "");
        githubUrl = prefs.getString("githubUrl", "");
        linkedinUrl = prefs.getString("linkedinUrl", "");
        portfolioUrl = prefs.getString("portfolioUrl", "");
        resumePdfName = prefs.getString("resumePdfName", "");
        resumePdfPages = prefs.getInt("resumePdfPages", 0);
        alertsEnabled = prefs.getBoolean("alertsEnabled", true);
        RadarAlertJobService.schedule(this, alertsEnabled);
        if (!prefs.getBoolean("v10_gi_init", false)) {
            prefs.edit().putBoolean("lightMode", false).putString("themeId", "cobalt_gi").putBoolean("v10_gi_init", true).apply();
        }
        lightMode = prefs.getBoolean("lightMode", false);
        themeId = prefs.getString("themeId", lightMode ? "light_gi" : "cobalt_gi");
        applyThemePalette();
        userStartYear = prefs.getInt("userStartYear", 2021);
        if (!prefs.getBoolean("v22_profile_migrated", false)) {
            hideSeniorRoles = false;
            prefs.edit()
                .putBoolean("hideSeniorRoles", false)
                .putInt("userStartYear", 2021)
                .putBoolean("v22_profile_migrated", true)
                .apply();
        } else {
            hideSeniorRoles = prefs.getBoolean("hideSeniorRoles", false);
        }
        String savedSkills = prefs.getString("skillsCsv", null);
        for (String s : (savedSkills != null ? savedSkills : DEFAULT_SKILLS).split(",")) {
            s = s.trim();
            if (!s.isEmpty() && !skillsList.contains(s)) skillsList.add(s);
        }
        Icon.init(this);
        buildUi();
        setupEdgeToEdge();
        loadCachedLeadsAsync();
        if ("saved".equals(getIntent() != null ? getIntent().getStringExtra("open_tab") : null)) {
            switchTab("saved", false);
        }
        refresh();
    }

    private void setupEdgeToEdge() {
        Window w = getWindow();
        if (w == null) return;
        if (Build.VERSION.SDK_INT >= 30) {
            w.setDecorFitsSystemWindows(false);
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
            if (w.getDecorView() != null) {
                WindowInsetsController ic = w.getInsetsController();
                if (ic != null) {
                    int flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    ic.setSystemBarsAppearance(lightMode ? flags : 0, flags);
                }
            }
        } else {
            w.setStatusBarColor(BG);
            w.setNavigationBarColor(BG);
        }
    }

    private void loadLeadStages() {
        leadStage.clear();
        String raw = prefs.getString("leadStagesJson", "");
        if (empty(raw)) return;
        try {
            JSONObject obj = new JSONObject(raw);
            java.util.Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = obj.optString(k, "");
                if (!v.isEmpty()) leadStage.put(k, v);
            }
        } catch (Exception ignored) {}
    }

    private void saveLeadStages() {
        try {
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, String> e : leadStage.entrySet()) {
                if (!empty(e.getValue())) obj.put(e.getKey(), e.getValue());
            }
            prefs.edit().putString("leadStagesJson", obj.toString()).apply();
        } catch (Exception ignored) {}
    }

    private void loadLeadNotes() {
        leadNotes.clear();
        String raw = prefs.getString("leadNotesJson", "");
        if (empty(raw)) return;
        try {
            JSONObject obj = new JSONObject(raw);
            java.util.Iterator<String> it = obj.keys();
            while (it.hasNext()) {
                String k = it.next();
                String v = obj.optString(k, "");
                if (!v.isEmpty()) leadNotes.put(k, v);
            }
        } catch (Exception ignored) {}
    }

    private void saveLeadNotes() {
        try {
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, String> e : leadNotes.entrySet()) {
                if (!empty(e.getValue())) obj.put(e.getKey(), e.getValue());
            }
            prefs.edit().putString("leadNotesJson", obj.toString()).apply();
        } catch (Exception ignored) {}
    }

    private String stageOf(String id) {
        String s = leadStage.get(id);
        if (!empty(s)) return s;
        return saved.contains(id) ? "saved" : "";
    }

    private void setStage(String id, String stage) {
        if (empty(stage)) {
            leadStage.remove(id);
        } else {
            leadStage.put(id, stage);
            if (!saved.contains(id)) {
                saved.add(id);
                prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
            }
        }
        saveLeadStages();
        updateBottomNavVisuals();
        if (navGlassLens != null) navGlassLens.requestRefresh();
    }

    protected void onPause() {
        super.onPause();
        persistSeen.run();
    }

    protected void onDestroy() {
        destroyed = true;
        main.removeCallbacksAndMessages(null);
        spinRefresh(false);
        ExecutorService fp = activeFetchPool;
        if (fp != null) fp.shutdownNow();
        ExecutorService ep = activeEnrichPool;
        if (ep != null) ep.shutdownNow();
        bgIo.shutdownNow();
        super.onDestroy();
    }

    public void onBackPressed() {
        if (filtersOverlay != null && filtersOverlay.getVisibility() == View.VISIBLE) {
            closeFilters();
            return;
        }
        if (skillsOverlay != null && skillsOverlay.getVisibility() == View.VISIBLE) {
            closeSkillsStudio();
            return;
        }
        if (detailOverlay != null && detailOverlay.getVisibility() == View.VISIBLE) {
            closeDetail();
            return;
        }
        if (!"radar".equals(activeTab)) {
            switchTab("radar", true);
            return;
        }
        if (!empty(searchQuery) && searchInput != null) {
            searchInput.setText("");
            return;
        }
        super.onBackPressed();
    }

    // ---------------------------------------------------------------- UI ----

    private void buildUi() {
        rootShell = new FrameLayout(this);
        rootShell.setBackgroundColor(BG);
        rootShell.setFocusable(true);
        rootShell.setFocusableInTouchMode(true);
        rootShell.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        rootShell.requestFocus();

        glassSceneRoot = new FrameLayout(this);
        rootShell.addView(glassSceneRoot, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        backdrop = new RadarBackdropView(this);
        backdrop.setTheme(themeId, lightMode);
        glassSceneRoot.addView(backdrop, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(this);
        contentRoot = root;
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(14), dp(14), 0);
        glassSceneRoot.addView(root, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // ---- Tab Content Stack ----
        FrameLayout tabStack = new FrameLayout(this);
        mainTabStack = tabStack;
        root.addView(tabStack, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        radarTabView = buildRadarTab();
        viewedTabView = buildViewedTab();
        savedTabView = buildSavedTab();
        insightsTabView = buildInsightsTab();
        profileTabView = buildProfileTab();
        sourcesTabView = buildSourcesTab();

        viewedTabView.setVisibility(View.GONE);
        savedTabView.setVisibility(View.GONE);
        insightsTabView.setVisibility(View.GONE);
        profileTabView.setVisibility(View.GONE);
        sourcesTabView.setVisibility(View.GONE);

        tabStack.addView(radarTabView, matchFrame());
        tabStack.addView(viewedTabView, matchFrame());
        tabStack.addView(savedTabView, matchFrame());
        tabStack.addView(insightsTabView, matchFrame());
        tabStack.addView(profileTabView, matchFrame());
        tabStack.addView(sourcesTabView, matchFrame());

        // ---- Floating Photorealistic Liquid-Glass Bottom Nav Dock ----
        bottomNavBar = buildBottomNav();
        bottomNavBar.setBackgroundColor(Color.TRANSPARENT);
        floatingGlassNav = new FrameLayout(this);
        floatingGlassNav.setBackgroundColor(Color.TRANSPARENT);
        floatingGlassNav.setClickable(true);
        navThumb = new View(this);
        GradientDrawable ntBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            lightMode ? new int[]{0x220F172A, 0x160F172A}
                : new int[]{Art.alpha(THEME_PRIMARY, 0x2A), Art.alpha(THEME_PRIMARY, 0x14)});
        ntBg.setCornerRadius(dp(12));
        ntBg.setStroke(Math.max(1, dp(0.85f)),
            lightMode ? 0x260F172A : Art.alpha(THEME_PRIMARY, 0x42));
        navThumb.setBackground(ntBg);
        FrameLayout.LayoutParams ntLp = new FrameLayout.LayoutParams(dp(56), dp(46), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        ntLp.leftMargin = dp(8);
        navGlassLens = new LiquidGlassLensView(this);
        navGlassLens.setSources(backdrop, mainTabStack);
        navGlassLens.setOptics(16f, 16f, 16f, 16f, 15f, 18f, 4.0f, navGlassTintColor(), THEME_PRIMARY, lightMode);
        floatingGlassNav.addView(navGlassLens, matchFrame());
        floatingGlassNav.addView(navThumb, ntLp);
        floatingGlassNav.addView(bottomNavBar, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams gnp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(60), Gravity.BOTTOM);
        gnp.leftMargin = dp(18);
        gnp.rightMargin = dp(18);
        gnp.bottomMargin = dp(12);
        rootShell.addView(floatingGlassNav, gnp);

        // ---- Floating Undo Snackbar Host ----
        undoHost = new FrameLayout(this);
        FrameLayout.LayoutParams ulp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        ulp.leftMargin = dp(16);
        ulp.rightMargin = dp(16);
        ulp.bottomMargin = dp(74);
        rootShell.addView(undoHost, ulp);

        // ---- Fullscreen Detail Overlay ----
        detailOverlay = new FrameLayout(this);
        detailOverlay.setBackgroundColor(Color.TRANSPARENT);
        detailOverlay.setElevation(dp(40));
        detailOverlay.setClickable(true);
        detailOverlay.setVisibility(View.GONE);
        rootShell.addView(detailOverlay, matchFrame());

        // ---- Filters Bottom Sheet Overlay ----
        filtersOverlay = new FrameLayout(this);
        filtersOverlay.setBackgroundColor(lightMode ? 0x55000000 : 0xA8020408);
        filtersOverlay.setVisibility(View.GONE);
        filtersOverlay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeFilters(); }
        });
        rootShell.addView(filtersOverlay, matchFrame());

        // ---- Skills Studio Bottom Sheet Overlay ----
        skillsOverlay = new FrameLayout(this);
        skillsOverlay.setBackgroundColor(lightMode ? 0x55000000 : 0xA8020408);
        skillsOverlay.setVisibility(View.GONE);
        skillsOverlay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeSkillsStudio(); }
        });
        rootShell.addView(skillsOverlay, matchFrame());

        rootShell.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                if (Build.VERSION.SDK_INT >= 30) {
                    Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    insetLeft = bars.left;
                    insetTop = bars.top;
                    insetRight = bars.right;
                    insetBottom = bars.bottom;
                } else {
                    insetLeft = insets.getSystemWindowInsetLeft();
                    insetTop = insets.getSystemWindowInsetTop();
                    insetRight = insets.getSystemWindowInsetRight();
                    insetBottom = insets.getSystemWindowInsetBottom();
                }
                applyInsets();
                return insets;
            }
        });
        setContentView(rootShell);
        updateBottomNavVisuals();    }

    private FrameLayout.LayoutParams matchFrame() {
        return new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    private void applyInsets() {
        if (contentRoot != null) {
            contentRoot.setPadding(insetLeft, dp(10) + insetTop, insetRight, insetBottom);
        }
        if (floatingGlassNav != null) {
            FrameLayout.LayoutParams gnp = (FrameLayout.LayoutParams) floatingGlassNav.getLayoutParams();
            gnp.leftMargin = dp(18) + insetLeft;
            gnp.rightMargin = dp(18) + insetRight;
            gnp.bottomMargin = dp(12) + insetBottom;
            floatingGlassNav.setLayoutParams(gnp);
        }
        if (undoHost != null) {
            FrameLayout.LayoutParams ulp = (FrameLayout.LayoutParams) undoHost.getLayoutParams();
            ulp.leftMargin = dp(16) + insetLeft;
            ulp.rightMargin = dp(16) + insetRight;
            ulp.bottomMargin = dp(86) + insetBottom;
            undoHost.setLayoutParams(ulp);
        }
        if (detailOverlay != null) {
            detailOverlay.setPadding(0, 0, 0, 0);
        }
        if (filtersOverlay != null) {
            filtersOverlay.setPadding(0, 0, 0, 0);
        }
        if (skillsOverlay != null) {
            skillsOverlay.setPadding(0, 0, 0, 0);
        }
    }

    private View themeVectorIcon(final boolean showMoon, final int color, final int sizePx) {
        return new View(this) {
            private final android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas c) {
                float w = getWidth(), h = getHeight(), cx = w * 0.5f, cy = h * 0.5f;
                float stroke = Math.max(2f, w * 0.085f);
                p.setColor(color);
                p.setStyle(android.graphics.Paint.Style.STROKE);
                p.setStrokeWidth(stroke);
                p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                if (showMoon) {
                    android.graphics.Path path = new android.graphics.Path();
                    float r = w * 0.34f;
                    android.graphics.RectF oval = new android.graphics.RectF(cx - r, cy - r, cx + r, cy + r);
                    path.addArc(oval, 40f, 240f);
                    path.quadTo(cx - r * 0.05f, cy - r * 0.05f, cx + r * (float) Math.cos(Math.toRadians(40)), cy + r * (float) Math.sin(Math.toRadians(40)));
                    c.drawPath(path, p);
                } else {
                    float r = w * 0.19f;
                    c.drawCircle(cx, cy, r, p);
                    float r1 = w * 0.31f, r2 = w * 0.43f;
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4.0;
                        float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                        c.drawLine(cx + ca * r1, cy + sa * r1, cx + ca * r2, cy + sa * r2, p);
                    }
                }
            }
        };
    }

    private void toggleTheme() {
        selectTheme("light_gi".equals(themeId) ? "cobalt_gi" : "light_gi");
    }

    private void selectTheme(String newThemeId) {
        if (newThemeId == null || newThemeId.equals(themeId)) return;
        themeId = newThemeId;
        lightMode = "light_gi".equals(themeId);
        prefs.edit().putString("themeId", themeId).putBoolean("lightMode", lightMode).apply();
        applyThemePalette();
        insightsCacheKey = "";
        final int prevSourcesScroll = sourcesScrollView != null ? sourcesScrollView.getScrollY() : 0;
        String prevTab = activeTab;
        String prevStatus = status != null ? status.getText().toString() : "";
        buildUi();
        if (backdrop != null) backdrop.setTheme(themeId, lightMode);
        setupEdgeToEdge();
        if (status != null && !empty(prevStatus)) status.setText(prevStatus);
        rebuildCategoryChips();
        render();
        switchTab(prevTab, false);
        updateBottomNavVisuals();
        hideKeyboard(rootShell);
        if ("sources".equals(prevTab) && sourcesScrollView != null && prevSourcesScroll > 0) {
            sourcesScrollView.post(new Runnable() {
                public void run() { sourcesScrollView.scrollTo(0, prevSourcesScroll); }
            });
        }
        if (rootShell != null) {
            rootShell.animate().cancel();
            rootShell.setScaleX(1f);
            rootShell.setScaleY(1f);
            rootShell.setAlpha(0.86f);
            rootShell.animate().alpha(1f).setDuration(180L)
                .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f))
                .start();
        }
    }

    private FrameLayout buildRadarTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        // ---- 1. Clean Top-Free Feed (pull down to refresh; Theme, Daily 15 & Sources live in Settings tab) ----
        status = new TextView(this);
        newBadge = badge("");
        refreshButton = null;
        refreshIcon = null;

        // ---- 2. Frameless Capsule Search + Top-Lit Filters Capsule ----
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        srLp.topMargin = dp(2);
        col.addView(searchRow, srLp);

        FrameLayout searchWrap = new FrameLayout(this);
        searchWrap.setBackground(matteBox(false, dp(10)));
        searchRow.addView(searchWrap, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        ImageView sIcon = icon("search", MUTED, dp(16));
        FrameLayout.LayoutParams siLp = new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        siLp.leftMargin = dp(15);
        searchWrap.addView(sIcon, siLp);

        searchInput = new EditText(this);
        searchInput.setHint("Search company, role, stack…");
        searchInput.setHintTextColor(FAINT);
        searchInput.setTextColor(INK);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        searchInput.setSingleLine(true);
        searchInput.setBackgroundColor(Color.TRANSPARENT);
        searchInput.setPadding(dp(40), 0, dp(36), 0);
        searchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        searchInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable e) {
                searchQuery = e.toString().trim();
                if (searchClearBtn != null)
                    searchClearBtn.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                renderLimit = PAGE_SIZE;
                render();
            }
        });
        searchInput.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) { hideKeyboard(v); return true; }
        });
        searchWrap.addView(searchInput, matchFrame());

        searchClearBtn = new FrameLayout(this);
        searchClearBtn.setVisibility(View.GONE);
        ((FrameLayout) searchClearBtn).addView(icon("close", MUTED, dp(15)),
            new FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER));
        searchClearBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tap(v); searchInput.setText(""); hideKeyboard(searchInput); }
        });
        searchWrap.addView(searchClearBtn, new FrameLayout.LayoutParams(dp(36), dp(42), Gravity.RIGHT | Gravity.CENTER_VERTICAL));

        FrameLayout filterOrb = new FrameLayout(this);
        filterOrb.setClickable(true);
        filterOrb.setBackground(framelessHover(8));
        filterOrb.addView(icon("sliders", INK, dp(18)), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        filterPillBtn = text("", 9.5f, lightMode ? 0xFFFFFFFF : 0xFF070911, true);
        filterPillBtn.setGravity(Gravity.CENTER);
        GradientDrawable badgeDot = new GradientDrawable();
        badgeDot.setShape(GradientDrawable.OVAL);
        badgeDot.setColor(THEME_PRIMARY);
        filterPillBtn.setBackground(badgeDot);
        filterPillBtn.setVisibility(View.GONE);
        FrameLayout.LayoutParams bdp = new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.TOP | Gravity.RIGHT);
        bdp.topMargin = dp(2); bdp.rightMargin = dp(2);
        filterOrb.addView(filterPillBtn, bdp);
        filterOrb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                hasSourceRect = v.getGlobalVisibleRect(lastSourceRect);
                showFilters(true);
            }
        });
        attachPressSpring(filterOrb);
        LinearLayout.LayoutParams fpLp = new LinearLayout.LayoutParams(dp(42), dp(42));
        fpLp.leftMargin = dp(10);
        searchRow.addView(filterOrb, fpLp);

        // ---- 3. Frameless Editorial Tab Strip with Theme-Lit Sliding Underline ----
        FrameLayout segHost = new FrameLayout(this);
        segHost.setPadding(0, 0, 0, 0);
        segHost.setBackground(null);

        View segHairline = new View(this);
        segHairline.setBackgroundColor(STROKE);
        segHost.addView(segHairline, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)), Gravity.BOTTOM));

        segThumb = new View(this);
        GradientDrawable ul = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{INK, THEME_PRIMARY});
        ul.setCornerRadius(dp(2));
        segThumb.setBackground(ul);
        segHost.addView(segThumb, new FrameLayout.LayoutParams(dp(56), dp(2.5f), Gravity.LEFT | Gravity.BOTTOM));

        categoryChipRow = new LinearLayout(this);
        categoryChipRow.setOrientation(LinearLayout.HORIZONTAL);
        categoryChipRow.setGravity(Gravity.CENTER_VERTICAL);
        segHost.addView(categoryChipRow, matchFrame());

        LinearLayout.LayoutParams catLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        catLp.topMargin = dp(10);
        col.addView(segHost, catLp);

        // ---- 4. Dynamic Active Filter Capsules (0px height when clean) ----
        HorizontalScrollView afScroll = new HorizontalScrollView(this);
        afScroll.setHorizontalScrollBarEnabled(false);
        activeFilterBar = new LinearLayout(this);
        activeFilterBar.setOrientation(LinearLayout.HORIZONTAL);
        activeFilterBar.setGravity(Gravity.CENTER_VERTICAL);
        afScroll.addView(activeFilterBar);
        LinearLayout.LayoutParams afLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        afLp.topMargin = dp(6);
        col.addView(afScroll, afLp);

        LinearLayout metaRibbon = new LinearLayout(this);
        metaRibbon.setOrientation(LinearLayout.HORIZONTAL);
        metaRibbon.setGravity(Gravity.CENTER_VERTICAL);
        metaRibbon.setPadding(dp(2), dp(6), dp(2), dp(4));
        feedCountLabel = text("Scanning…", 11.5f, MUTED, true);
        feedCountLabel.setFontFeatureSettings("tnum");
        metaRibbon.addView(feedCountLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        feedSortLabel = text(sortDisplayName() + " ⌄", 12f, MUTED, true);
        feedSortLabel.setPadding(dp(8), dp(4), dp(2), dp(4));
        feedSortLabel.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                final String[] keys = {"match", "recent", "pay", "tc", "company"};
                final String[] names = {"Top Match", "Newest First", "Highest Base Pay", "Highest Est. TC", "Company A–Z"};
                int curIdx = 0;
                for (int k = 0; k < keys.length; k++) if (keys[k].equals(sort)) { curIdx = k; break; }
                showSpatialActionSheet("Sort Opportunities", names, curIdx, new java.util.function.Consumer<Integer>() {
                    public void accept(Integer w) {
                        sort = keys[w];
                        prefs.edit().putString("sort", sort).apply();
                        FlipAnimator.begin(metaRibbon, 180L);
                        if (feedSortLabel != null) feedSortLabel.setText(sortDisplayName() + " ⌄");
                        rebuildCategoryChips();
                        renderWithFlip(260L);
                    }
                });
            }
        });
        metaRibbon.addView(feedSortLabel);
        col.addView(metaRibbon);

        quickFilterRow = null;
        rebuildCategoryChips();

        pullHint = text("Scanning…", 11, MUTED, true);
        pullHint.setGravity(Gravity.CENTER);
        pullHint.setVisibility(View.GONE);
        col.addView(pullHint, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(22)));

        // ---- 5. Frameless Illuminated 120Hz Feed ListView ----
        feedListView = new android.widget.ListView(this);
        feedListView.setDivider(null);
        feedListView.setDividerHeight(0);
        feedListView.setVerticalScrollBarEnabled(false);
        feedListView.setVerticalFadingEdgeEnabled(true);
        feedListView.setFadingEdgeLength(dp(26));
        feedListView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        feedListView.setSelector(android.R.color.transparent);
        feedListView.setBackgroundColor(Color.TRANSPARENT);
        feedListView.setCacheColorHint(Color.TRANSPARENT);
        feedListView.setClipToPadding(false);
        feedListView.setPadding(0, dp(2), 0, dp(104));
        feedAdapter = new FeedAdapter();
        feedListView.setAdapter(feedAdapter);

        FrameLayout feedHost = new FrameLayout(this);
        feedHost.addView(feedListView, matchFrame());
        col.addView(feedHost, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Floating Optical Liquid-Glass Pull-to-Refresh Pill (floats over feed!)
        final LinearLayout ptrPill = new LinearLayout(this);
        ptrPill.setOrientation(LinearLayout.HORIZONTAL);
        ptrPill.setGravity(Gravity.CENTER_VERTICAL);
        ptrPill.setPadding(dp(14), dp(8), dp(16), dp(8));
        ptrPill.setBackground(new GlassSurfaceDrawable(lightMode, false, true, dp(14), densityF()));
        ptrPill.setAlpha(0f);
        ptrPill.setTranslationY(-dp(44));
        final ImageView ptrIcon = icon("refresh", INK, dp(16));
        LinearLayout.LayoutParams pip = new LinearLayout.LayoutParams(dp(16), dp(16));
        pip.rightMargin = dp(8);
        ptrPill.addView(ptrIcon, pip);
        final TextView ptrText = text("Pull to refresh", 12.5f, INK, true);
        ptrPill.addView(ptrText);
        FrameLayout.LayoutParams pplp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        pplp.topMargin = dp(6);
        feedHost.addView(ptrPill, pplp);

        // True rubber-band 120Hz Pull-to-Refresh physics
        final float ptrTrigger = dp(68);
        final float ptrMax = dp(128);
        final boolean[] ptrTracking = {false};
        final boolean[] ptrActive = {false};
        final boolean[] ptrArmed = {false};
        final float[] ptrStartY = {0f};
        final float[] ptrStartX = {0f};
        final float[] ptrCur = {0f};

        feedListView.setOnTouchListener(new View.OnTouchListener() {
            private boolean atTop() {
                if (feedListView.getChildCount() == 0) return true;
                return feedListView.getFirstVisiblePosition() == 0
                    && feedListView.getChildAt(0).getTop() >= feedListView.getPaddingTop() - 3;
            }
            @Override public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        ptrStartX[0] = ev.getRawX();
                        ptrStartY[0] = ev.getRawY();
                        ptrTracking[0] = true;
                        ptrActive[0] = false;
                        ptrArmed[0] = false;
                        ptrCur[0] = 0f;
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        if (!ptrTracking[0]) {
                            ptrStartX[0] = ev.getRawX();
                            ptrStartY[0] = ev.getRawY();
                            ptrTracking[0] = true;
                            return false;
                        }
                        float dx = ev.getRawX() - ptrStartX[0];
                        float dy = ev.getRawY() - ptrStartY[0];
                        if (!ptrActive[0]) {
                            if (atTop() && dy > touchSlop * 1.2f && dy > Math.abs(dx) * 1.3f) {
                                ptrActive[0] = true;
                                ptrStartY[0] = ev.getRawY();
                                dy = 0f;
                            } else {
                                return false;
                            }
                        }
                        if (dy <= 0f) {
                            ptrCur[0] = 0f;
                            feedListView.setTranslationY(0f);
                            ptrPill.setAlpha(0f);
                            return false;
                        }
                        // Logarithmic iOS rubber-band damping
                        float pull = (float) (ptrMax * (1.0 - Math.exp(-dy / (double) dp(240))));
                        ptrCur[0] = pull;
                        feedListView.setTranslationY(pull);
                        float frac = Math.min(1f, pull / ptrTrigger);
                        ptrPill.setAlpha(frac);
                        ptrPill.setTranslationY(-dp(28) + pull * 0.52f);
                        ptrPill.setScaleX(0.86f + frac * 0.14f);
                        ptrPill.setScaleY(0.86f + frac * 0.14f);
                        ptrIcon.setRotation(pull * 3.4f);
                        boolean nowArmed = pull >= ptrTrigger;
                        if (nowArmed != ptrArmed[0]) {
                            ptrArmed[0] = nowArmed;
                            haptics.tick(ptrPill);
                            ptrText.setText(nowArmed ? "Release to refresh" : "Pull to refresh");
                            if (nowArmed) {
                                ptrPill.animate().scaleX(1.05f).scaleY(1.05f).setDuration(90).withEndAction(new Runnable() {
                                    public void run() { ptrPill.animate().scaleX(1f).scaleY(1f).setDuration(90).start(); }
                                }).start();
                            }
                        }
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        ptrTracking[0] = false;
                        if (ptrActive[0]) {
                            ptrActive[0] = false;
                            if (ptrArmed[0]) {
                                ptrArmed[0] = false;
                                confirmTap(ptrPill);
                                ptrText.setText("Refreshing…");
                                ptrPill.animate().translationY(dp(8)).alpha(1f).scaleX(1f).scaleY(1f)
                                    .setDuration(180).setInterpolator(new DecelerateInterpolator()).start();
                                ptrIcon.animate().rotationBy(720f).setDuration(1200).start();
                                feedListView.animate().translationY(dp(54)).setDuration(200)
                                    .setInterpolator(new DecelerateInterpolator()).start();
                                refresh();
                                main.postDelayed(new Runnable() {
                                    public void run() {
                                        feedListView.animate().translationY(0f).setDuration(260)
                                            .setInterpolator(new DecelerateInterpolator()).start();
                                        ptrPill.animate().translationY(-dp(44)).alpha(0f).setDuration(220).start();
                                    }
                                }, 1350L);
                            } else {
                                feedListView.animate().translationY(0f).setDuration(240)
                                    .setInterpolator(new DecelerateInterpolator()).start();
                                ptrPill.animate().translationY(-dp(44)).alpha(0f).setDuration(180).start();
                            }
                            return true;
                        }
                        return false;
                }
                return false;
            }
        });

        return wrap;
    }

    private static final class RowHolder {
        Lead lead;
        LinearLayout fg;
        FrameLayout swipeBg;
        GradientDrawable swipeBgDrawable;
        TextView leftLbl, rightLbl;
        ImageView logoIv;
        TextView coV, titleV, payV, tcV, stackV;
        LinearLayout botRow;
    }

    private final class FeedAdapter extends android.widget.BaseAdapter {
        void clearCache() {}
        public int getCount() { return renderedItems.size(); }
        public Object getItem(int position) { return renderedItems.get(position); }
        public long getItemId(int position) { return position; }

        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int position) { return renderedItems.get(position).isGroup ? 1 : 0; }

        public View getView(int position, View convertView, ViewGroup parent) {
            final FeedItem item = renderedItems.get(position);
            if (item.isGroup) {
                LinearLayout row = (convertView instanceof LinearLayout && "co_hdr".equals(convertView.getTag()))
                    ? (LinearLayout) convertView : new LinearLayout(MainActivity.this);
                row.removeAllViews();
                row.setTag("co_hdr");
                FlipAnimator.setKey(row, "grp:" + item.coKey);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14), dp(13), dp(14), dp(13));
                boolean exp = expandedCompanies.contains(item.coKey);
                row.setBackground(matteBox(exp, dp(10)));
                ImageView iv = new ImageView(MainActivity.this);
                iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int pad = dp(4); iv.setPadding(pad, pad, pad, pad);
                iv.setBackground(matteBox(false, dp(8)));
                iv.setClipToOutline(true);
                bindLogoFast(item.coName, iv);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(30), dp(30));
                ilp.rightMargin = dp(12);
                row.addView(iv, ilp);

                LinearLayout mid = new LinearLayout(MainActivity.this);
                mid.setOrientation(LinearLayout.VERTICAL);
                TextView cn = text(item.coName, 15.5f, exp ? ON_INK : INK, true);
                mid.addView(cn);
                String sub = item.count + (item.count == 1 ? " role" : " roles");
                if (item.maxBase > 0) sub += " · up to $" + fmtK(item.maxBase);
                TextView sb = text(sub, 12f, exp ? ON_INK : MUTED, false);
                mid.addView(sb);
                row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView chev = text(exp ? "⌃" : "⌄", 18f, exp ? ON_INK : MUTED, true);
                row.addView(chev);

                row.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        haptics.tick(v);
                        if (expandedCompanies.contains(item.coKey)) expandedCompanies.remove(item.coKey);
                        else expandedCompanies.add(item.coKey);
                        renderWithFlip(250L);
                    }
                });
                return row;
            }
            final Lead l = item.lead;
            final RowHolder h;
            if (convertView == null || !(convertView.getTag() instanceof RowHolder)) {
                h = new RowHolder();
                FrameLayout outer = new FrameLayout(MainActivity.this);
                outer.setLayoutParams(new android.widget.AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                h.swipeBg = new FrameLayout(MainActivity.this);
                h.swipeBgDrawable = panel(0x00000000, 0x00000000, dp(16), 0);
                h.swipeBg.setBackground(h.swipeBgDrawable);
                h.swipeBg.setVisibility(View.INVISIBLE);
                h.leftLbl = text("Save", 13.5f, lightMode ? EMERALD : 0xFFE8C99B, true);
                h.leftLbl.setGravity(Gravity.CENTER_VERTICAL);
                h.leftLbl.setPadding(dp(20), 0, 0, 0);
                h.swipeBg.addView(h.leftLbl, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
                h.rightLbl = text("Pass", 13.5f, CORAL, true);
                h.rightLbl.setGravity(Gravity.CENTER_VERTICAL);
                h.rightLbl.setPadding(0, 0, dp(20), 0);
                h.swipeBg.addView(h.rightLbl, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
                outer.addView(h.swipeBg, matchFrame());

                h.fg = new LinearLayout(MainActivity.this);
                h.fg.setOrientation(LinearLayout.VERTICAL);
                h.fg.setBackgroundColor(Color.TRANSPARENT);
                h.fg.setPadding(0, dp(22), 0, 0);
                outer.addView(h.fg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                LinearLayout topRow = new LinearLayout(MainActivity.this);
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(Gravity.CENTER_VERTICAL);
                h.logoIv = new ImageView(MainActivity.this);
                h.logoIv.setScaleType(ImageView.ScaleType.FIT_CENTER);
                int pad = dp(4);
                h.logoIv.setPadding(pad, pad, pad, pad);
                h.logoIv.setBackground(matteBox(false, dp(8)));
                h.logoIv.setClipToOutline(true);
                LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(32), dp(32));
                llp.rightMargin = dp(10);
                topRow.addView(h.logoIv, llp);

                h.coV = text("", 12.5f, MUTED, false);
                h.coV.setMaxLines(1);
                h.coV.setEllipsize(android.text.TextUtils.TruncateAt.END);
                topRow.addView(h.coV, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));


                h.fg.addView(topRow);

                h.titleV = text("", 17.5f, INK, true);
                h.titleV.setMaxLines(2);
                h.titleV.setEllipsize(android.text.TextUtils.TruncateAt.END);
                h.titleV.setLetterSpacing(-0.025f);
                h.titleV.setLineSpacing(dp(2.5f), 1.0f);
                LinearLayout.LayoutParams tiLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tiLp.topMargin = dp(6);
                h.fg.addView(h.titleV, tiLp);

                h.botRow = new LinearLayout(MainActivity.this);
                h.botRow.setOrientation(LinearLayout.HORIZONTAL);
                h.botRow.setGravity(Gravity.CENTER_VERTICAL);
                LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                brLp.topMargin = dp(7);
                h.payV = text("", 15.5f, lightMode ? INK : 0xFFE8C99B, true);
                h.payV.setFontFeatureSettings("tnum");
                h.botRow.addView(h.payV);
                h.tcV = text("", 12.5f, MUTED, false);
                h.botRow.addView(h.tcV);
                h.stackV = text("", 12, FAINT, false);
                h.stackV.setMaxLines(1);
                h.stackV.setEllipsize(android.text.TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                skLp.leftMargin = dp(10);
                h.botRow.addView(h.stackV, skLp);
                h.fg.addView(h.botRow, brLp);

                LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.8f)));
                dLp.topMargin = dp(21);
                h.fg.addView(lightBeamDivider(), dLp);

                final float thresh = dp(84);
                h.fg.setLongClickable(true);
            h.fg.setOnLongClickListener(new View.OnLongClickListener() {
                public boolean onLongClick(View v) {
                    if (h.lead == null) return false;
                    final Lead bl = h.lead;
                    confirmTap(v);
                    String[] opts = {
                        saved.contains(bl.id) ? "Remove from Saved" : "Save Opportunity",
                        "Check Levels.fyi ↗",
                        "Copy Job Link",
                        "Pass / Hide"
                    };
                    String hdrTitle = empty(bl.company) ? cleanDisplayTitle(bl) : (bl.company + " · " + cleanDisplayTitle(bl));
                    showSpatialActionSheet(hdrTitle, opts, -1, new java.util.function.Consumer<Integer>() {
                        public void accept(Integer which) {
                            if (which == 0) toggleSavedWithFeedback(bl);
                            else if (which == 1 && !empty(bl.company)) openUrl(buildLevelsUrl(bl.company));
                            else if (which == 2 && !empty(bl.url)) {
                                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText("opportunity", bl.url)); showUndo("Link copied", null); }
                            } else if (which == 3) hideLeadWithUndo(bl, h.fg);
                        }
                    });
                    return true;
                }
            });
            h.fg.setOnTouchListener(new View.OnTouchListener() {
                    float downX, downY;
                    boolean swiping, armed;
                    public boolean onTouch(View v, MotionEvent e) {
                        Lead cur = h.lead;
                        if (cur == null) return false;
                        switch (e.getActionMasked()) {
                            case MotionEvent.ACTION_DOWN:
                                downX = e.getRawX(); downY = e.getRawY();
                                swiping = false; armed = false;
                                return true;
                            case MotionEvent.ACTION_MOVE:
                                float dx = e.getRawX() - downX;
                                float dy = e.getRawY() - downY;
                                if (!swiping && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.4f) {
                                    swiping = true;
                                    h.swipeBg.setVisibility(View.VISIBLE);
                                    if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                                }
                                if (swiping) {
                                    float clamped = Math.max(-dp(120), Math.min(dp(120), dx));
                                    h.fg.setTranslationX(clamped);
                                    boolean isRight = clamped > 0;
                                    h.leftLbl.setVisibility(isRight ? View.VISIBLE : View.INVISIBLE);
                                    h.rightLbl.setVisibility(isRight ? View.INVISIBLE : View.VISIBLE);
                                    h.swipeBgDrawable.setColor(Art.alpha(isRight ? (lightMode ? EMERALD : 0xFFE8C99B) : CORAL, Math.min(40, Math.round(Math.abs(clamped) * 0.35f))));
                                    boolean nowArmed = Math.abs(clamped) >= thresh;
                                    if (nowArmed != armed) { armed = nowArmed; haptics.swipeArm(v); }
                                    return true;
                                }
                                return false;
                            case MotionEvent.ACTION_UP:
                            case MotionEvent.ACTION_CANCEL:
                                if (swiping) {
                                    float tx = h.fg.getTranslationX();
                                    boolean fire = e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(tx) >= thresh;
                                    RadarSpring.springTranslate(h.fg, 0f, 0f, 620f, 34f);
                                    h.swipeBg.setVisibility(View.INVISIBLE);
                                    if (fire) {
                                        if (tx > 0) toggleSavedWithFeedback(cur);
                                        else hideLeadWithUndo(cur, v);
                                    }
                                    return true;
                                }
                                if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(e.getRawX() - downX) < touchSlop) {
                                    tap(v);
                                    hasSourceRect = v.getGlobalVisibleRect(lastSourceRect);
                                    openDetail(cur);
                                }
                                return true;
                        }
                        return false;
                    }
                });

                outer.setTag(h);
                convertView = outer;
            } else {
                h = (RowHolder) convertView.getTag();
            }

            // Fast O(1) bind (zero view allocations!)
            h.lead = l;
            FlipAnimator.setKey(convertView, "lead:" + l.id);
            convertView.animate().cancel();
            convertView.setAlpha(1f);
            convertView.setTranslationY(0f);
            convertView.setScaleX(1f);
            convertView.setScaleY(1f);
            h.fg.animate().cancel();
            h.fg.setAlpha(1f);
            h.fg.setTranslationX(0f);
            h.fg.setScaleX(1f);
            h.fg.setScaleY(1f);
            h.swipeBg.setVisibility(View.INVISIBLE);
            boolean isSav = saved.contains(l.id);
            h.leftLbl.setText(isSav ? "Unsave" : "Save");
            h.leftLbl.setTextColor(lightMode ? EMERALD : 0xFFE8C99B);

            String coName = empty(l.company) ? (l.source == null ? "" : l.source) : l.company;
            bindLogoFast(coName, h.logoIv);

            StringBuilder mb = new StringBuilder();
            if (!empty(coName)) mb.append(coName);
            if (l.isRemote) mb.append(mb.length() > 0 ? " · Remote" : "Remote");
            else if (l.usExplicit) mb.append(mb.length() > 0 ? " · US" : "US");
            String ageStr = postedLabel(l.postedAt);
            if (!empty(ageStr)) mb.append(mb.length() > 0 ? " · " : "").append(ageStr);
            h.coV.setText(mb.toString());
            h.coV.setTextColor(MUTED);

            if (isSav || !empty(stageOf(l.id))) {
                String st = stageOf(l.id);
                mb.append(" · ").append(empty(st) ? "Saved" : st);
                h.coV.setText(mb.toString());
            }

            h.titleV.setText(cleanDisplayTitle(l));
            h.titleV.setTextColor(INK);

            String payStr = displayPay(l);
            boolean hasP = !empty(payStr);
            h.payV.setVisibility(hasP ? View.VISIBLE : View.GONE);
            if (hasP) {
                h.payV.setText(payStr);
                h.payV.setTextColor(lightMode ? INK : 0xFFF2F5FF);
            }
            boolean hasTc = hasP && l.totalCompEst > l.baseMid + 5000;
            h.tcV.setVisibility(hasTc ? View.VISIBLE : View.GONE);
            if (hasTc) {
                h.tcV.setText("  ·  ~$" + fmtK(l.totalCompEst) + " TC");
                h.tcV.setTextColor(THEME_WARM);
            }
            boolean hasStk = !empty(l.techStack);
            h.stackV.setVisibility(hasStk ? View.VISIBLE : View.GONE);
            if (hasStk) {
                String[] toks = l.techStack.split(" · ");
                h.stackV.setText(toks.length >= 2 ? (toks[0] + " · " + toks[1]) : toks[0]);
                h.stackV.setGravity(hasP ? Gravity.END : Gravity.START);
                h.stackV.setTextColor(FAINT);
            }
            h.botRow.setVisibility((hasP || hasStk) ? View.VISIBLE : View.GONE);
            return convertView;
        }
    }

    private void bindLogoFast(final String company, final ImageView iv) {
        final String domain = companyDomain(company);
        iv.setTag(domain);
        android.graphics.Bitmap cached = empty(domain) ? null : logoCache.get(domain);
        if (cached != null) {
            iv.setImageBitmap(cached);
            iv.setBackground(panel(0xFFFFFFFF, STROKE, dp(5), 1));
            return;
        }
        iv.setImageDrawable(null);
        iv.setBackground(new Art.Avatar(empty(company) ? "?" : company, densityF()));
        if (empty(domain) || logoFailed.contains(domain)) return;
        logoPool.execute(new Runnable() {
            public void run() {
                try {
                    URL u = new URL("https://www.google.com/s2/favicons?domain=" + URLEncoder.encode(domain, "UTF-8") + "&sz=64");
                    HttpURLConnection c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(3500); c.setReadTimeout(3500);
                    c.setRequestProperty("User-Agent", "OpportunityRadar/11.0");
                    if (c.getResponseCode() == 200) {
                        final android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(c.getInputStream());
                        if (bmp != null && bmp.getWidth() >= 16) {
                            logoCache.put(domain, bmp);
                            main.post(new Runnable() {
                                public void run() {
                                    if (domain.equals(iv.getTag())) {
                                        iv.setImageBitmap(bmp);
                                        iv.setBackground(panel(0xFFFFFFFF, STROKE, dp(5), 1));
                                    }
                                }
                            });
                            return;
                        }
                    }
                    logoFailed.add(domain);
                } catch (Exception ignored) { logoFailed.add(domain); }
            }
        });
    }

    private View companyAccordionRow(final FeedItem item) {
        final boolean isOpen = expandedCompanies.contains(item.coKey);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(isOpen ? (lightMode ? 0x08000000 : 0x0CFFFFFF) : 0x00000000);
        wrap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                if (expandedCompanies.contains(item.coKey)) expandedCompanies.remove(item.coKey);
                else expandedCompanies.add(item.coKey);
                renderWithFlip(250L);
            }
        });

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(2), dp(15), dp(2), dp(15));
        wrap.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View logo = companyLogoView(item.coName, 28);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(28), dp(28));
        llp.rightMargin = dp(12);
        row.addView(logo, llp);

        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout topLine = new LinearLayout(this);
        topLine.setOrientation(LinearLayout.HORIZONTAL);
        topLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView coV = text(item.coName, 16, INK, true);
        coV.setLetterSpacing(-0.015f);
        topLine.addView(coV);
        String metaCnt = item.count + (item.newCount > 0 ? (" · " + item.newCount + " new") : " roles");
        TextView cntV = text(metaCnt, 11.5f, item.newCount > 0 ? EMERALD : MUTED, true);
        cntV.setPadding(dp(8), dp(2), dp(8), dp(2));
        cntV.setBackground(matteChip());
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.leftMargin = dp(8);
        topLine.addView(cntV, clp);
        mid.addView(topLine);
        if (!empty(item.preview)) {
            TextView prev = text(item.preview, 12.5f, MUTED, false);
            prev.setMaxLines(1);
            prev.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams pvp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pvp.topMargin = dp(3);
            mid.addView(prev, pvp);
        }
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout right = new LinearLayout(this);
        right.setOrientation(LinearLayout.VERTICAL);
        right.setGravity(Gravity.END);
        if (item.maxBase >= 45000) {
            right.addView(text("$" + fmtK(item.maxBase) + " max", 14.5f, INK, true));
        }
        right.addView(text((isOpen ? "▾ " : "▸ ") + item.topScore + "%", 11.5f, isOpen ? GOLD : MUTED, true));
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.leftMargin = dp(10);
        row.addView(right, rlp);

        View hr = new View(this);
        hr.setBackgroundColor(STROKE);
        wrap.addView(hr, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.6f))));
        return wrap;
    }

    private FrameLayout buildViewedTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(10), 0, dp(12));
        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView vt = text("Viewed", 24, INK, true);
        vt.setLetterSpacing(-0.03f);
        titleCol.addView(vt);
        titleCol.addView(text("Recently opened roles · hidden from Radar", 12.5f, MUTED, false));
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clearBtn = text("Clear", 13f, CORAL, true);
        clearBtn.setPadding(dp(10), dp(8), dp(2), dp(8));
        clearBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                FlipAnimator.begin(viewedFeed, 220L);
                seen.clear();
                seenUrls.clear();
                capAndSave("seen", seen, 5000);
                capAndSave("seenUrls", seenUrls, 5000);
                updateBottomNavVisuals();
                renderViewedTab();
                render();
                showUndo("Restored viewed opportunities to Radar", null);
            }
        });
        header.addView(clearBtn);
        col.addView(header);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(26));
        sv.setClipToPadding(false);
        viewedFeed = new LinearLayout(this);
        viewedFeed.setOrientation(LinearLayout.VERTICAL);
        viewedFeed.setPadding(0, dp(4), 0, dp(120));
        sv.addView(viewedFeed, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    private void renderViewedTab() { renderViewedTab(true); }

    private void renderViewedTab(boolean animateStagger) {
        if (viewedFeed == null) return;
        viewedFeed.removeAllViews();
        int shown = 0;
        for (Lead l : allLeads) {
            if (l.nonUsdCurrency || hidden.contains(l.id)) continue;
            if (!isViewed(l)) continue;
            View cv = card(l, false);
            FlipAnimator.setKey(cv, "lead:" + l.id);
            viewedFeed.addView(cv);
            shown++;
            if (shown >= 120) break;
        }
        if (shown == 0) {
            TextView emp = text("No viewed opportunities yet.\nAny job you open in Radar moves here automatically.", 14, MUTED, false);
            emp.setGravity(Gravity.CENTER);
            emp.setPadding(dp(20), dp(64), dp(20), dp(20));
            viewedFeed.addView(emp);
        } else if (animateStagger) {
            FlipAnimator.staggerChildren(viewedFeed, 14L, dp(8));
        }
    }

    private FrameLayout buildSavedTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(0, dp(10), 0, dp(8));
        TextView st = text("Saved", 24, INK, true);
        st.setLetterSpacing(-0.03f);
        header.addView(st);
        header.addView(text("Pipeline tracker · Saved → Applied → Interview", 12.5f, MUTED, false));
        col.addView(header);

        HorizontalScrollView stageScroll = new HorizontalScrollView(this);
        stageScroll.setHorizontalScrollBarEnabled(false);
        FrameLayout stageHost = new FrameLayout(this);
        savedStageThumb = new View(this);
        GradientDrawable sul = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{INK, THEME_PRIMARY});
        sul.setCornerRadius(dp(2));
        savedStageThumb.setBackground(sul);
        stageHost.addView(savedStageThumb, new FrameLayout.LayoutParams(dp(52), dp(2.5f), Gravity.LEFT | Gravity.BOTTOM));

        savedStageRow = new LinearLayout(this);
        savedStageRow.setOrientation(LinearLayout.HORIZONTAL);
        savedStageRow.setGravity(Gravity.CENTER_VERTICAL);
        stageHost.addView(savedStageRow, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        stageScroll.addView(stageHost, new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        slp.topMargin = dp(2);
        col.addView(stageScroll, slp);

        View stageRule = new View(this);
        stageRule.setBackgroundColor(lightMode ? 0x12000000 : 0x16FFFFFF);
        col.addView(stageRule, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f))));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(26));
        sv.setClipToPadding(false);
        savedFeed = new LinearLayout(this);
        savedFeed.setOrientation(LinearLayout.VERTICAL);
        savedFeed.setPadding(0, dp(6), 0, dp(120));
        sv.addView(savedFeed, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    private int insightsLensOrder(String l) {
        if ("overview".equals(l)) return 0;
        if ("comp".equals(l)) return 1;
        if ("velocity".equals(l)) return 2;
        return 3;
    }

    private void rebuildInsightsLensBar() {
        if (insightsLensRow == null) return;
        insightsLensRow.removeAllViews();
        String[][] lenses = {
            {"overview", "Overview"}, {"comp", "Comp"}, {"velocity", "Velocity"}, {"market", "Market"}
        };
        for (int i = 0; i < lenses.length; i++) {
            final String key = lenses[i][0];
            boolean on = key.equals(insightsLens);
            TextView tv = text(lenses[i][1], 13.5f, on ? INK : MUTED, on);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setPadding(dp(4), dp(8), dp(4), dp(10));
            if (on && insightsLensThumb != null) {
                final TextView activeView = tv;
                insightsLensRow.post(new Runnable() {
                    public void run() {
                        FlipAnimator.slideThumb(insightsLensThumb, activeView, 0, true);
                    }
                });
            }
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (key.equals(insightsLens)) return;
                    haptics.tick(v);
                    int dir = insightsLensOrder(key) >= insightsLensOrder(insightsLens) ? 1 : -1;
                    prevInsightsLens = insightsLens;
                    insightsLens = key;
                    rebuildInsightsLensBar();
                    renderInsightsTab(false);
                    FlipAnimator.directionalSlide(insightsBody, dir, dp(22), 210L);
                }
            });
            insightsLensRow.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
    }

    private FrameLayout buildInsightsTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(0, dp(10), 0, dp(6));
        TextView it = text("Insights", 24, INK, true);
        it.setLetterSpacing(-0.03f);
        topRow.addView(it, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        insightsScopePill = text("Filter ⌄", 12.5f, THEME_PRIMARY, true);
        insightsScopePill.setPadding(dp(8), dp(6), dp(2), dp(6));
        insightsScopePill.setBackground(null);
        insightsScopePill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                hasSourceRect = v.getGlobalVisibleRect(lastSourceRect);
                showFilters(true);
            }
        });
        topRow.addView(insightsScopePill);
        col.addView(topRow);

        // Frameless Editorial Underline Tab Strip with Sliding FLIP Thumb (matches Main Feed 1:1)
        FrameLayout segHost = new FrameLayout(this);
        View segHairline = new View(this);
        segHairline.setBackgroundColor(STROKE);
        segHost.addView(segHairline, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)), Gravity.BOTTOM));

        insightsLensThumb = new View(this);
        GradientDrawable iul = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{INK, THEME_PRIMARY});
        iul.setCornerRadius(dp(2));
        insightsLensThumb.setBackground(iul);
        segHost.addView(insightsLensThumb, new FrameLayout.LayoutParams(dp(56), dp(2.5f), Gravity.LEFT | Gravity.BOTTOM));

        insightsLensRow = new LinearLayout(this);
        insightsLensRow.setOrientation(LinearLayout.HORIZONTAL);
        insightsLensRow.setGravity(Gravity.CENTER_VERTICAL);
        segHost.addView(insightsLensRow, matchFrame());
        rebuildInsightsLensBar();

        LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        lrp.topMargin = dp(4);
        col.addView(segHost, lrp);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(26));
        sv.setClipToPadding(false);
        insightsBody = new LinearLayout(this);
        insightsBody.setOrientation(LinearLayout.VERTICAL);
        insightsBody.setPadding(0, dp(14), 0, dp(124));
        sv.addView(insightsBody, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    // --------------------------------------------------------- profile ----

    private FrameLayout buildProfileTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        topRow.setPadding(0, dp(10), 0, dp(6));
        TextView pt = text("Profile", 24, INK, true);
        pt.setLetterSpacing(-0.03f);
        topRow.addView(pt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        profileLensStatus = text("", 12f, colEmerald(), true);
        profileLensStatus.setFontFeatureSettings("tnum");
        profileLensStatus.setPadding(dp(8), dp(6), dp(8), dp(6));
        profileLensStatus.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                if (!"audit".equals(profileLens)) {
                    profileLens = "audit";
                    rebuildProfileLensBar();
                    renderProfileTab(false);
                    FlipAnimator.directionalSlide(profileBody, 1, dp(22), 210L);
                }
            }
        });
        topRow.addView(profileLensStatus);

        FrameLayout gearOrb = new FrameLayout(this);
        gearOrb.setBackground(framelessHover(8));
        gearOrb.setClickable(true);
        attachPressSpring(gearOrb);
        ImageView gearIv = icon("settings", MUTED, dp(18));
        gearOrb.addView(gearIv, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        gearOrb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                switchTab("sources", true);
            }
        });
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        goLp.leftMargin = dp(4);
        topRow.addView(gearOrb, goLp);
        col.addView(topRow);

        FrameLayout segHost = new FrameLayout(this);
        View segHairline = new View(this);
        segHairline.setBackgroundColor(STROKE);
        segHost.addView(segHairline, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)), Gravity.BOTTOM));

        profileLensThumb = new View(this);
        GradientDrawable pul = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{INK, THEME_PRIMARY});
        pul.setCornerRadius(dp(2));
        profileLensThumb.setBackground(pul);
        segHost.addView(profileLensThumb, new FrameLayout.LayoutParams(dp(56), dp(2.5f), Gravity.LEFT | Gravity.BOTTOM));

        profileLensRow = new LinearLayout(this);
        profileLensRow.setOrientation(LinearLayout.HORIZONTAL);
        profileLensRow.setGravity(Gravity.CENTER_VERTICAL);
        segHost.addView(profileLensRow, matchFrame());
        rebuildProfileLensBar();
        profileLensRow.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or_, int ob) {
                if (r - l <= 0 || profileLensThumb == null) return;
                int idx = profileLensOrder(profileLens);
                if (idx >= 0 && idx < profileLensRow.getChildCount()) {
                    final View activeSeg = profileLensRow.getChildAt(idx);
                    if (activeSeg != null && activeSeg.getWidth() > 0 && profileLensThumb.getWidth() != activeSeg.getWidth()) {
                        v.post(new Runnable() {
                            public void run() {
                                FlipAnimator.slideThumb(profileLensThumb, activeSeg, 0, false);
                            }
                        });
                    }
                }
            }
        });

        LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40));
        lrp.topMargin = dp(4);
        col.addView(segHost, lrp);

        ScrollView sv = new ScrollView(this);
        profileScrollView = sv;
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(26));
        sv.setClipToPadding(false);
        profileBody = new LinearLayout(this);
        profileBody.setOrientation(LinearLayout.VERTICAL);
        profileBody.setPadding(0, dp(14), 0, dp(136));
        sv.addView(profileBody, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    private int profileLensOrder(String l) {
        if ("overview".equals(l)) return 0;
        if ("preview".equals(l)) return 1;
        return 2;
    }

    private void rebuildProfileLensBar() {
        if (profileLensRow == null) return;
        profileLensRow.removeAllViews();
        String[][] lenses = {
            {"overview", "Overview"},
            {"preview", "Resume"},
            {"audit", "ATS & AI"}
        };
        for (int i = 0; i < lenses.length; i++) {
            final String key = lenses[i][0];
            boolean on = key.equals(profileLens);
            TextView tv = text(lenses[i][1], 13.5f, on ? INK : MUTED, on);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setPadding(dp(4), dp(8), dp(4), dp(10));
            if (on && profileLensThumb != null) {
                final TextView activeView = tv;
                profileLensRow.post(new Runnable() {
                    public void run() {
                        FlipAnimator.slideThumb(profileLensThumb, activeView, 0, true);
                    }
                });
            }
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (key.equals(profileLens)) return;
                    haptics.tick(v);
                    int dir = profileLensOrder(key) >= profileLensOrder(profileLens) ? 1 : -1;
                    profileLens = key;
                    rebuildProfileLensBar();
                    renderProfileTab(false);
                    FlipAnimator.directionalSlide(profileBody, dir, dp(22), 210L);
                }
            });
            profileLensRow.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }
    }

    private Lead activeAuditLead() {
        if (auditTargetIdx >= 0 && auditTargetIdx < auditTargetPool.size()) {
            return auditTargetPool.get(auditTargetIdx);
        }
        return null;
    }

    private ProfileEngine.AuditResult runCurrentProfileAudit() {
        Lead target = activeAuditLead();
        String tTitle = target != null ? cleanDisplayTitle(target) : "";
        String tDesc = target != null ? target.description : "";
        boolean hasPdf = !empty(resumePdfName) && new File(getFilesDir(), "profile-resume.pdf").exists();
        return ProfileEngine.audit(resumeText, skillsList, tTitle, tDesc,
            githubUrl, linkedinUrl, profileEmail, hasPdf, resumePdfPages);
    }

    private void renderProfileTab() { renderProfileTab(true); }

    private void renderProfileTab(boolean animateStagger) {
        if (profileBody == null) return;
        ProfileEngine.AuditResult audit = runCurrentProfileAudit();
        if (profileLensStatus != null) {
            if (empty(resumeText)) {
                profileLensStatus.setText("Add resume ›");
                profileLensStatus.setTextColor(colSapphire());
            } else {
                profileLensStatus.setText(audit.atsScore + "% ATS · " + audit.humanScore + "% Human");
                profileLensStatus.setTextColor(audit.atsScore >= 75 && audit.humanScore >= 70 ? colEmerald() : colGold());
            }
        }
        profileBody.removeAllViews();
        if ("preview".equals(profileLens)) {
            renderProfilePreviewLens(profileBody, audit);
        } else if ("audit".equals(profileLens)) {
            renderProfileAuditLens(profileBody, audit);
        } else {
            renderProfileOverviewLens(profileBody, audit);
        }
        if (animateStagger) FlipAnimator.staggerChildren(profileBody, 14L, dp(8));
    }

    private View profileLinkPill(String label, boolean filled, final Runnable onClick) {
        TextView p = text(filled ? (label + " ↗") : ("+ " + label), 12f, filled ? INK : MUTED, filled);
        p.setSingleLine(true);
        p.setPadding(dp(12), dp(6), dp(12), dp(6));
        p.setBackground(matteChip());
        attachPressSpring(p);
        p.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                onClick.run();
            }
        });
        return p;
    }

    private String shortHandle(String raw, String prefixMarker) {
        if (empty(raw)) return "";
        String s = raw.trim().replaceFirst("^https?://(www\\.)?", "");
        if (!empty(prefixMarker)) {
            int idx = s.toLowerCase(Locale.US).indexOf(prefixMarker);
            if (idx >= 0) s = s.substring(idx + prefixMarker.length());
        }
        s = s.replaceAll("^/+|/+$", "");
        if (s.length() > 22) s = s.substring(0, 21) + "…";
        return s;
    }

    private EditText sheetField(LinearLayout parent, String label, String val, String hint, boolean topSpace) {
        TextView lbl = sectionLabel(label);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        llp.topMargin = topSpace ? dp(9) : 0;
        llp.bottomMargin = dp(4);
        parent.addView(lbl, llp);

        EditText ed = new EditText(this);
        ed.setText(val);
        ed.setHint(hint);
        ed.setSingleLine(true);
        ed.setTextColor(INK);
        ed.setHintTextColor(FAINT);
        ed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        ed.setPadding(dp(12), dp(8), dp(12), dp(8));
        ed.setBackground(matteBox(false, dp(10)));
        parent.addView(ed, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(40)));
        return ed;
    }

    private void seedSampleProfileAndResume() {
        boolean dirtyProfile = false;
        if (empty(profileName)) { profileName = "Alex Rivera"; dirtyProfile = true; }
        if (empty(profileHeadline)) { profileHeadline = "Senior Full-Stack Engineer"; dirtyProfile = true; }
        if (empty(profileEmail)) { profileEmail = "alex@example.com"; dirtyProfile = true; }
        if (empty(githubUrl)) { githubUrl = "github.com/alexrivera"; dirtyProfile = true; }
        if (empty(linkedinUrl)) { linkedinUrl = "linkedin.com/in/alexrivera"; dirtyProfile = true; }
        resumeText = ProfileEngine.sampleResumeTemplate(profileName, profileHeadline, userYoe(), skillsList, githubUrl, linkedinUrl, profileEmail);
        SharedPreferences.Editor ed = prefs.edit().putString("resumeText", resumeText);
        if (dirtyProfile) {
            ed.putString("profileName", profileName)
              .putString("profileHeadline", profileHeadline)
              .putString("profileEmail", profileEmail)
              .putString("githubUrl", githubUrl)
              .putString("linkedinUrl", linkedinUrl);
        }
        ed.apply();
    }

    private void showEditProfileSheet() {
        if (skillsOverlay == null) return;
        skillsOverlay.removeAllViews();
        skillsOverlay.setVisibility(View.VISIBLE);
        animateSpatialDepth(1f, 280L);
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        skillsOverlay.setBackgroundColor(sheetScrimColor());
        skillsOverlay.setAlpha(0f);
        skillsOverlay.animate().alpha(1f).setDuration(180).start();
        skillsOverlay.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { closeSkillsStudio(); }
        });

        final float sheetRadius = dp(22);
        final LinearLayout sheet = new LinearLayout(this);
        activeSkillsSheet = sheet;
        sheet.setOrientation(LinearLayout.VERTICAL);
        final GradientDrawable sGlass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, modalSheetGlassColors());
        sGlass.setCornerRadii(new float[]{sheetRadius, sheetRadius, sheetRadius, sheetRadius, 0, 0, 0, 0});
        sGlass.setStroke(Math.max(1, dp(0.95f)), lightMode ? 0x380F172A : Art.alpha(THEME_PRIMARY, 0x48));
        sheet.setBackground(sGlass);
        sheet.setPadding(dp(20) + insetLeft, dp(12), dp(20) + insetRight, insetBottom + dp(18));
        sheet.setClickable(true);
        sheet.setElevation(dp(24));
        FrameLayout.LayoutParams sLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        sLp.topMargin = dp(48) + insetTop;
        skillsOverlay.addView(sheet, sLp);
        FlipAnimator.sheetIn(sheet, dp(180), 280L);

        View grab = new View(this);
        GradientDrawable gBg = new GradientDrawable();
        gBg.setCornerRadius(dp(99));
        gBg.setColor(lightMode ? 0x33000000 : 0x3CFFFFFF);
        grab.setBackground(gBg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(40), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = dp(10);
        sheet.addView(grab, glp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(text("Edit Identity & Links", 20, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView closeBtn = text("Cancel", 13.5f, MUTED, true);
        closeBtn.setPadding(dp(10), dp(6), dp(2), dp(6));
        closeBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { haptics.tick(v); closeSkillsStudio(); }
        });
        head.addView(closeBtn);
        sheet.addView(head);

        ScrollView fsv = new ScrollView(this);
        fsv.setVerticalScrollBarEnabled(false);
        fsv.setVerticalFadingEdgeEnabled(true);
        fsv.setFadingEdgeLength(dp(14));
        LinearLayout fCol = new LinearLayout(this);
        fCol.setOrientation(LinearLayout.VERTICAL);
        fCol.setPadding(0, dp(8), 0, dp(6));

        // Pair 1: Display Name + Location
        LinearLayout pair1 = new LinearLayout(this);
        pair1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout p1L = new LinearLayout(this); p1L.setOrientation(LinearLayout.VERTICAL);
        LinearLayout p1R = new LinearLayout(this); p1R.setOrientation(LinearLayout.VERTICAL);
        final EditText edName = sheetField(p1L, "DISPLAY NAME", profileName, "Alex Rivera", false);
        final EditText edLoc  = sheetField(p1R, "LOCATION", profileLocation, "SF / Remote US", false);
        LinearLayout.LayoutParams cLpL = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLpL.rightMargin = dp(5);
        LinearLayout.LayoutParams cLpR = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        cLpR.leftMargin = dp(5);
        pair1.addView(p1L, cLpL);
        pair1.addView(p1R, cLpR);
        fCol.addView(pair1);

        final EditText edHead = sheetField(fCol, "HEADLINE", profileHeadline, "Senior Full-Stack Engineer", true);
        final EditText edMail = sheetField(fCol, "EMAIL", profileEmail, "you@domain.com", true);

        // Pair 2: GitHub + LinkedIn
        LinearLayout pair2 = new LinearLayout(this);
        pair2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout p2L = new LinearLayout(this); p2L.setOrientation(LinearLayout.VERTICAL);
        LinearLayout p2R = new LinearLayout(this); p2R.setOrientation(LinearLayout.VERTICAL);
        final EditText edGh = sheetField(p2L, "GITHUB", githubUrl, "github.com/user", true);
        final EditText edLi = sheetField(p2R, "LINKEDIN", linkedinUrl, "linkedin.com/in/user", true);
        pair2.addView(p2L, new LinearLayout.LayoutParams(cLpL));
        pair2.addView(p2R, new LinearLayout.LayoutParams(cLpR));
        fCol.addView(pair2);

        final EditText edWeb = sheetField(fCol, "PORTFOLIO / WEBSITE", portfolioUrl, "https://yoursite.dev", true);

        fsv.addView(fCol, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams fsvLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        fsvLp.topMargin = dp(2);
        sheet.addView(fsv, fsvLp);

        TextView saveBtn = text("Save Identity & Links", 14.5f, ON_INK, true);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setPadding(dp(20), dp(13), dp(20), dp(13));
        saveBtn.setBackground(litCapsule(true));
        attachPressSpring(saveBtn);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                profileName = edName.getText().toString().trim();
                profileHeadline = edHead.getText().toString().trim();
                profileLocation = edLoc.getText().toString().trim();
                profileEmail = edMail.getText().toString().trim();
                githubUrl = edGh.getText().toString().trim();
                linkedinUrl = edLi.getText().toString().trim();
                portfolioUrl = edWeb.getText().toString().trim();
                prefs.edit()
                    .putString("profileName", profileName)
                    .putString("profileHeadline", profileHeadline)
                    .putString("profileLocation", profileLocation)
                    .putString("profileEmail", profileEmail)
                    .putString("githubUrl", githubUrl)
                    .putString("linkedinUrl", linkedinUrl)
                    .putString("portfolioUrl", portfolioUrl)
                    .apply();
                closeSkillsStudio();
                if (profileBody != null) {
                    FlipAnimator.begin(profileBody, 240L);
                    renderProfileTab(false);
                }
                showUndo("Profile identity saved", null);
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = dp(12);
        sheet.addView(saveBtn, slp);
    }

    private void renderProfileOverviewLens(final LinearLayout body, ProfileEngine.AuditResult audit) {
        String dispName = !empty(profileName) ? profileName : "Software Engineer";
        String dispHead = !empty(profileHeadline) ? profileHeadline : ("Full-Stack · " + userYoe() + "y SWE (since " + userStartYear + ")");
        String locSuffix = empty(profileLocation) ? "" : (" · " + profileLocation);

        // Hero Identity Row (Avatar + Name/Subtitle + Edit Pill)
        LinearLayout heroRow = new LinearLayout(this);
        heroRow.setOrientation(LinearLayout.HORIZONTAL);
        heroRow.setGravity(Gravity.CENTER_VERTICAL);
        heroRow.setPadding(0, dp(4), 0, dp(8));

        ImageView av = new ImageView(this);
        av.setImageDrawable(new Art.Avatar(dispName, densityF()));
        LinearLayout.LayoutParams avLp = new LinearLayout.LayoutParams(dp(48), dp(48));
        avLp.rightMargin = dp(14);
        heroRow.addView(av, avLp);

        LinearLayout idCol = new LinearLayout(this);
        idCol.setOrientation(LinearLayout.VERTICAL);
        TextView nameHero = text(dispName, 22f, INK, true);
        nameHero.setLetterSpacing(-0.025f);
        idCol.addView(nameHero);
        TextView subHero = text(dispHead + locSuffix, 12.5f, MUTED, false);
        subHero.setMaxLines(2);
        idCol.addView(subHero);
        heroRow.addView(idCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView editPill = text("Edit", 12.5f, INK, true);
        editPill.setPadding(dp(14), dp(7), dp(14), dp(7));
        editPill.setBackground(litCapsule(false));
        attachPressSpring(editPill);
        editPill.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { haptics.tick(v); showEditProfileSheet(); }
        });
        LinearLayout.LayoutParams epLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        epLp.leftMargin = dp(10);
        heroRow.addView(editPill, epLp);
        body.addView(heroRow);

        // Bespoke 4-Column Vector Link Icon Tiles
        LinearLayout linkGrid = new LinearLayout(this);
        linkGrid.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lgLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lgLp.topMargin = dp(6); lgLp.bottomMargin = dp(12);

        String ghShort = shortHandle(ProfileEngine.normalizeGithubUrl(githubUrl), "github.com/");
        String liShort = shortHandle(ProfileEngine.normalizeLinkedinUrl(linkedinUrl), "linkedin.com/in/");
        String webShort = shortHandle(ProfileEngine.normalizeWebUrl(portfolioUrl), "");
        String[] lKinds = {"github", "linkedin", "web", "email"};
        String[] lCaps = {
            !empty(ghShort) ? ("@" + ghShort) : "GitHub",
            !empty(liShort) ? liShort : "LinkedIn",
            !empty(webShort) ? webShort : "Website",
            !empty(profileEmail) ? profileEmail : "Email"
        };
        boolean[] lActives = {!empty(ghShort), !empty(liShort), !empty(webShort), !empty(profileEmail)};
        Runnable[] lActions = {
            new Runnable() { public void run() {
                String u = ProfileEngine.normalizeGithubUrl(githubUrl);
                if (empty(u)) showEditProfileSheet(); else openUrl(u);
            }},
            new Runnable() { public void run() {
                String u = ProfileEngine.normalizeLinkedinUrl(linkedinUrl);
                if (empty(u)) showEditProfileSheet(); else openUrl(u);
            }},
            new Runnable() { public void run() {
                String u = ProfileEngine.normalizeWebUrl(portfolioUrl);
                if (empty(u)) showEditProfileSheet(); else openUrl(u);
            }},
            new Runnable() { public void run() {
                if (empty(profileEmail)) showEditProfileSheet();
                else {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) {
                        cm.setPrimaryClip(ClipData.newPlainText("email", profileEmail));
                        showUndo("Copied email address", null);
                    }
                }
            }}
        };
        for (int i = 0; i < lKinds.length; i++) {
            final Runnable act = lActions[i];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            CustomUiViews.LinkIconTileView tile = new CustomUiViews.LinkIconTileView(
                this, lKinds[i], lActives[i], colSapphire(), lightMode);
            attachPressSpring(tile);
            tile.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { haptics.tick(v); act.run(); }
            });
            cell.addView(tile, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
            TextView cap = text(lCaps[i], 10.5f, lActives[i] ? INK : MUTED, lActives[i]);
            cap.setGravity(Gravity.CENTER);
            cap.setSingleLine(true);
            cap.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(4);
            cell.addView(cap, clp);
            LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < lKinds.length - 1) cellLp.rightMargin = dp(8);
            linkGrid.addView(cell, cellLp);
        }
        body.addView(linkGrid, lgLp);

        body.addView(editorialHairline());

        // Dual Custom Canvas Radial Gauges (ATS Readiness & Human Authenticity)
        boolean hasRes = !empty(resumeText);
        boolean hasPdf = !empty(resumePdfName) && new File(getFilesDir(), "profile-resume.pdf").exists();
        LinearLayout gaugeRow = new LinearLayout(this);
        gaugeRow.setOrientation(LinearLayout.HORIZONTAL);
        gaugeRow.setPadding(0, dp(10), 0, dp(8));

        InsightsChartViews.ScoreArcView atsGauge = new InsightsChartViews.ScoreArcView(
            this, hasRes ? audit.atsScore : 0, hasRes ? (audit.atsScore + "%") : "—",
            "ATS Readiness", hasRes ? (audit.atsScore >= 75 ? colEmerald() : colGold()) : MUTED, lightMode);
        InsightsChartViews.ScoreArcView humGauge = new InsightsChartViews.ScoreArcView(
            this, hasRes ? audit.humanScore : 0, hasRes ? (audit.humanScore + "%") : "—",
            hasRes ? ("Human · " + audit.aiRiskPct + "% AI") : "No resume",
            hasRes ? (audit.humanScore >= 70 ? colEmerald() : colGold()) : MUTED, lightMode);

        View.OnClickListener openAudit = new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                profileLens = "audit";
                rebuildProfileLensBar();
                renderProfileTab(false);
                FlipAnimator.directionalSlide(profileBody, 1, dp(22), 210L);
            }
        };
        atsGauge.setOnClickListener(openAudit);
        humGauge.setOnClickListener(openAudit);
        LinearLayout.LayoutParams g1Lp = new LinearLayout.LayoutParams(0, dp(116), 1f);
        g1Lp.rightMargin = dp(6);
        gaugeRow.addView(atsGauge, g1Lp);
        LinearLayout.LayoutParams g2Lp = new LinearLayout.LayoutParams(0, dp(116), 1f);
        g2Lp.leftMargin = dp(6);
        gaugeRow.addView(humGauge, g2Lp);
        body.addView(gaugeRow);
        body.addView(editorialHairline());

        // Custom Miniature Resume Document Card Row
        LinearLayout resPreviewRow = new LinearLayout(this);
        resPreviewRow.setOrientation(LinearLayout.HORIZONTAL);
        resPreviewRow.setGravity(Gravity.CENTER_VERTICAL);
        resPreviewRow.setPadding(0, dp(12), 0, dp(12));
        resPreviewRow.setBackground(framelessHover(10));
        attachPressSpring(resPreviewRow);
        CustomUiViews.ResumeMiniThumbView miniDoc = new CustomUiViews.ResumeMiniThumbView(
            this, hasRes, audit.metricPct, hasPdf, colSapphire(), lightMode);
        resPreviewRow.addView(miniDoc, new LinearLayout.LayoutParams(dp(42), dp(54)));

        LinearLayout resMetaCol = new LinearLayout(this);
        resMetaCol.setOrientation(LinearLayout.VERTICAL);
        resMetaCol.addView(text("Resume Preview & Import", 14.5f, INK, true));
        String resSub = !empty(resumePdfName)
            ? (resumePdfName + " · " + resumePdfPages + "p · " + audit.metricPct + "% metrics")
            : (empty(resumeText) ? "Import PDF or paste plain-text CV" : (audit.wordCount + " words · " + audit.metricPct + "% metric density"));
        TextView resSubTv = text(resSub, 12f, MUTED, false);
        resSubTv.setSingleLine(true);
        resSubTv.setEllipsize(android.text.TextUtils.TruncateAt.END);
        resMetaCol.addView(resSubTv);
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rmLp.leftMargin = dp(12);
        rmLp.rightMargin = dp(8);
        resPreviewRow.addView(resMetaCol, rmLp);
        resPreviewRow.addView(text("Open ›", 12.5f, colSapphire(), true));
        resPreviewRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                profileLens = "preview";
                rebuildProfileLensBar();
                renderProfileTab(false);
                FlipAnimator.directionalSlide(profileBody, 1, dp(22), 210L);
            }
        });
        body.addView(resPreviewRow);
        body.addView(editorialHairline());

        // Interactive Touch-Scrubbable Career Experience Timeline Ruler
        TextView yoeLbl = sectionLabel("EXPERIENCE CALIBRATION (DRAG TIMELINE)");
        LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ylp.topMargin = dp(16); ylp.bottomMargin = dp(6);
        body.addView(yoeLbl, ylp);
        CustomUiViews.ExperienceTimelineView timeline = new CustomUiViews.ExperienceTimelineView(
            this, Math.max(2016, Math.min(2024, userStartYear)), 2016, 2024, colSapphire(), lightMode,
            new java.util.function.Consumer<Integer>() {
                public void accept(Integer yr) {
                    if (yr == null || yr == userStartYear) return;
                    userStartYear = yr;
                    prefs.edit().putInt("userStartYear", userStartYear).apply();
                    insightsCacheKey = "";
                    rescoreAndRender();
                    if ("sources".equals(activeTab)) renderSourcesTab(false);
                }
            });
        body.addView(timeline, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(68)));

        // Top Market-Demand Skill Bars (replacing 21-pill sprawl) + Collapsed Manage Drawer
        LinearLayout skDemandHdr = new LinearLayout(this);
        skDemandHdr.setOrientation(LinearLayout.HORIZONTAL);
        skDemandHdr.setGravity(Gravity.CENTER_VERTICAL);
        skDemandHdr.addView(sectionLabel("LIVE SKILL DEMAND (" + skillsList.size() + " TRACKED)"),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        skDemandHdr.addView(text("Tap bar to filter ›", 11f, colSapphire(), true));
        LinearLayout.LayoutParams sdhLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sdhLp.topMargin = dp(18); sdhLp.bottomMargin = dp(6);
        body.addView(skDemandHdr, sdhLp);

        final LinearLayout skBarsCol = new LinearLayout(this);
        skBarsCol.setOrientation(LinearLayout.VERTICAL);
        body.addView(skBarsCol, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final LinearLayout skillsManagerCol = new LinearLayout(this);
        skillsManagerCol.setOrientation(LinearLayout.VERTICAL);

        LinearLayout skHdr = new LinearLayout(this);
        skHdr.setOrientation(LinearLayout.HORIZONTAL);
        skHdr.setGravity(Gravity.CENTER_VERTICAL);
        final TextView skTitle = sectionLabel("TAP CHIP TO REMOVE");
        skHdr.addView(skTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView skReset = text("Reset Defaults", 12f, CORAL, true);
        skReset.setPadding(dp(8), dp(4), 0, dp(4));
        skHdr.addView(skReset);
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shLp.topMargin = dp(4); shLp.bottomMargin = dp(8);
        skillsManagerCol.addView(skHdr, shLp);

        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText skillIn = new EditText(this);
        skillIn.setHint("Add skill (e.g. rust, graphql, aws)…");
        skillIn.setSingleLine(true);
        skillIn.setTextColor(INK);
        skillIn.setHintTextColor(FAINT);
        skillIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        skillIn.setPadding(dp(12), 0, dp(12), 0);
        skillIn.setBackground(matteBox(false, dp(10)));
        skillIn.setImeOptions(EditorInfo.IME_ACTION_DONE);
        addRow.addView(skillIn, new LinearLayout.LayoutParams(0, dp(40), 1f));

        TextView addSkBtn = text("Add", 13.5f, INK, true);
        addSkBtn.setGravity(Gravity.CENTER);
        addSkBtn.setPadding(dp(16), 0, dp(16), 0);
        addSkBtn.setBackground(litCapsule(false));
        attachPressSpring(addSkBtn);
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
        abLp.leftMargin = dp(8);
        addRow.addView(addSkBtn, abLp);
        skillsManagerCol.addView(addRow);

        final LinearLayout chipsCol = new LinearLayout(this);
        chipsCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ccLp.topMargin = dp(10);
        skillsManagerCol.addView(chipsCol, ccLp);

        final LinearLayout sugCol = new LinearLayout(this);
        sugCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        scLp.topMargin = dp(10);
        skillsManagerCol.addView(sugCol, scLp);

        final Runnable[] rebuildSkills = new Runnable[1];
        rebuildSkills[0] = new Runnable() {
            public void run() {
                // Recompute Top 6 Market-Demand Skill Bars from live pool
                skBarsCol.removeAllViews();
                final List<String> skCopy = new ArrayList<>(skillsList);
                final Map<String, Integer> counts = new LinkedHashMap<>();
                for (String s : skCopy) counts.put(s, 0);
                for (Lead l : allLeads) {
                    String hay = l.scoreHay;
                    if (hay == null) {
                        hay = ((l.title == null ? "" : l.title) + " " + (l.techStack == null ? "" : l.techStack)).toLowerCase(Locale.US);
                    }
                    for (String s : skCopy) {
                        if (hay.contains(s.toLowerCase(Locale.US))) counts.put(s, counts.get(s) + 1);
                    }
                }
                List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
                Collections.sort(sorted, new Comparator<Map.Entry<String, Integer>>() {
                    public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                        return Integer.compare(b.getValue(), a.getValue());
                    }
                });
                int topMax = sorted.isEmpty() ? 1 : Math.max(1, sorted.get(0).getValue());
                int showN = Math.min(6, sorted.size());
                for (int i = 0; i < showN; i++) {
                    final String sk = sorted.get(i).getKey();
                    int cnt = sorted.get(i).getValue();
                    float frac = Math.max(0.08f, cnt / (float) topMax);
                    skBarsCol.addView(barRow(sk, frac, cnt + " roles",
                        i == 0 ? colEmerald() : colSapphire(), new Runnable() {
                            public void run() { jumpToRadarSearch(sk); }
                        }));
                }

                java.util.Map<String, android.graphics.Rect> first = FlipAnimator.captureKeyedBoundsDeep(chipsCol);
                skTitle.setText("TRACKED SKILLS (" + skillsList.size() + ") · TAP CHIP TO REMOVE");
                chipsCol.removeAllViews();
                LinearLayout curRow = null;
                int rowChars = 0;
                for (final String s : new ArrayList<>(skillsList)) {
                    if (curRow == null || rowChars + s.length() > 30) {
                        curRow = new LinearLayout(MainActivity.this);
                        curRow.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        rlp.bottomMargin = dp(7);
                        chipsCol.addView(curRow, rlp);
                        rowChars = 0;
                    }
                    LinearLayout chip = new LinearLayout(MainActivity.this);
                    FlipAnimator.setKey(chip, "prof_skill:" + s);
                    chip.setOrientation(LinearLayout.HORIZONTAL);
                    chip.setGravity(Gravity.CENTER_VERTICAL);
                    chip.setPadding(dp(11), dp(6), dp(9), dp(6));
                    chip.setBackground(matteChip());
                    chip.addView(text(s, 12, INK, false));
                    ImageView x = icon("close", MUTED, dp(11));
                    LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(dp(11), dp(11));
                    xp.leftMargin = dp(6);
                    chip.addView(x, xp);
                    chip.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            haptics.tick(v);
                            skillsList.remove(s);
                            saveSkills();
                            rescoreAndRender();
                            rebuildSkills[0].run();
                        }
                    });
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    clp.rightMargin = dp(7);
                    curRow.addView(chip, clp);
                    rowChars += s.length() + 4;
                }
                if (!first.isEmpty()) FlipAnimator.playKeyedFlipDeep(chipsCol, first, 240L);

                // Refresh live suggested skills
                sugCol.removeAllViews();
                List<String> sugs = new ArrayList<>();
                for (String mk : new String[]{"typescript", "python", "rust", "go", "kubernetes", "aws", "postgres", "redis", "graphql", "docker", "llm", "react"}) {
                    if (!skillsList.contains(mk)) sugs.add(mk);
                    if (sugs.size() >= 6) break;
                }
                if (!sugs.isEmpty()) {
                    TextView sl = sectionLabel("SUGGESTED IN-DEMAND SKILLS (TAP TO ADD)");
                    LinearLayout.LayoutParams sllp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    sllp.bottomMargin = dp(7);
                    sugCol.addView(sl, sllp);
                    LinearLayout sRow = new LinearLayout(MainActivity.this);
                    sRow.setOrientation(LinearLayout.HORIZONTAL);
                    HorizontalScrollView hsv = new HorizontalScrollView(MainActivity.this);
                    hsv.setHorizontalScrollBarEnabled(false);
                    hsv.addView(sRow);
                    for (final String ms : sugs) {
                        TextView sc = text("+ " + ms, 12, colSapphire(), true);
                        sc.setPadding(dp(11), dp(6), dp(11), dp(6));
                        sc.setBackground(matteChip());
                        sc.setOnClickListener(new View.OnClickListener() {
                            public void onClick(View v) {
                                haptics.tick(v);
                                addSkill(ms);
                                rebuildSkills[0].run();
                            }
                        });
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        lp.rightMargin = dp(6);
                        sRow.addView(sc, lp);
                    }
                    sugCol.addView(hsv);
                }
            }
        };
        rebuildSkills[0].run();

        LinearLayout.LayoutParams drwLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        drwLp.topMargin = dp(10);
        body.addView(collapsibleDrawer("Manage All Tracked Skills (" + skillsList.size() + ")", skillsManagerCol, false), drwLp);

        skReset.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                skillsList.clear();
                for (String s : DEFAULT_SKILLS.split(",")) skillsList.add(s.trim());
                saveSkills();
                rescoreAndRender();
                rebuildSkills[0].run();
            }
        });
        skillIn.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) {
                addSkill(skillIn.getText().toString());
                skillIn.setText("");
                rebuildSkills[0].run();
                return true;
            }
        });
        addSkBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                addSkill(skillIn.getText().toString());
                skillIn.setText("");
                rebuildSkills[0].run();
            }
        });
    }

    private void launchResumePicker() {
        try {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf", "text/plain", "text/markdown"});
            startActivityForResult(i, REQUEST_IMPORT_RESUME);
        } catch (Exception e) {
            showUndo("No file picker available on device", null);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_IMPORT_RESUME && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            String dispName = "imported-resume";
            try (android.database.Cursor c = getContentResolver().query(uri, null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (idx >= 0) dispName = c.getString(idx);
                }
            } catch (Exception ignored) {}
            final String fileName = dispName;
            final String mime = getContentResolver().getType(uri);
            final boolean isPdf = (mime != null && mime.contains("pdf")) || fileName.toLowerCase(Locale.US).endsWith(".pdf");
            bgIo.execute(new Runnable() {
                public void run() {
                    try (InputStream is = getContentResolver().openInputStream(uri)) {
                        if (is == null) return;
                        if (isPdf) {
                            File dst = new File(getFilesDir(), "profile-resume.pdf");
                            try (FileOutputStream fos = new FileOutputStream(dst)) {
                                byte[] buf = new byte[8192];
                                int n;
                                while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
                            }
                            int pages = 0;
                            try (android.os.ParcelFileDescriptor pfd = android.os.ParcelFileDescriptor.open(dst, android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                                 android.graphics.pdf.PdfRenderer pr = new android.graphics.pdf.PdfRenderer(pfd)) {
                                pages = pr.getPageCount();
                            } catch (Throwable ignored) {}
                            final int fPages = pages;
                            main.post(new Runnable() {
                                public void run() {
                                    resumePdfName = fileName;
                                    resumePdfPages = fPages;
                                    profilePreviewMode = "pdf";
                                    prefs.edit().putString("resumePdfName", resumePdfName).putInt("resumePdfPages", resumePdfPages).apply();
                                    renderProfileTab(false);
                                    showUndo("Imported PDF (" + fPages + (fPages == 1 ? " page)" : " pages)"), null);
                                }
                            });
                        } else {
                            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                            StringBuilder sb = new StringBuilder();
                            String ln;
                            while ((ln = br.readLine()) != null) {
                                sb.append(ln).append('\n');
                                if (sb.length() > 60000) break;
                            }
                            final String txt = sb.toString().trim();
                            main.post(new Runnable() {
                                public void run() {
                                    resumeText = txt;
                                    prefs.edit().putString("resumeText", resumeText).apply();
                                    profilePreviewMode = "editorial";
                                    renderProfileTab(false);
                                    showUndo("Imported " + fileName, null);
                                }
                            });
                        }
                    } catch (Throwable t) {
                        main.post(new Runnable() {
                            public void run() { showUndo("Could not read selected file", null); }
                        });
                    }
                }
            });
        }
    }

    private CharSequence highlightResumeMetrics(String txt) {
        if (empty(txt)) return "";
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(txt);
        Matcher m = Pattern.compile("\\$\\d[\\d,.]*[kKmMbB]?(?:/\\w+)?|\\b\\d+(?:\\.\\d+)?(?:%|k|K|M|B|ms|x|\\+)\\b").matcher(txt);
        int hi = colEmerald();
        while (m.find()) {
            sb.setSpan(new android.text.style.ForegroundColorSpan(hi), m.start(), m.end(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), m.start(), m.end(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return sb;
    }

    private void renderProfilePreviewLens(final LinearLayout body, ProfileEngine.AuditResult audit) {
        // Calm hairline typographic action strip (zero stacked solid rectangles)
        HorizontalScrollView asv = new HorizontalScrollView(this);
        asv.setHorizontalScrollBarEnabled(false);
        LinearLayout actRow = new LinearLayout(this);
        actRow.setOrientation(LinearLayout.HORIZONTAL);
        actRow.setGravity(Gravity.CENTER_VERTICAL);
        actRow.setPadding(0, dp(2), 0, dp(10));

        LinearLayout impWrap = new LinearLayout(this);
        impWrap.setOrientation(LinearLayout.HORIZONTAL);
        impWrap.setGravity(Gravity.CENTER_VERTICAL);
        impWrap.setPadding(0, dp(4), dp(8), dp(4));
        ImageView upIv = icon("upload", colSapphire(), dp(14));
        LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(dp(14), dp(14));
        uLp.rightMargin = dp(6);
        impWrap.addView(upIv, uLp);
        impWrap.addView(text("Import PDF/TXT", 13f, colSapphire(), true));
        impWrap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmTap(v); launchResumePicker(); }
        });
        actRow.addView(impWrap);

        final LinearLayout editorWrap = new LinearLayout(this);
        editorWrap.setOrientation(LinearLayout.VERTICAL);
        editorWrap.setVisibility(empty(resumeText) && empty(resumePdfName) ? View.VISIBLE : View.GONE);

        TextView dot1 = text(" · ", 13f, FAINT, false);
        actRow.addView(dot1);
        TextView editBtn = text("Edit Text", 13f, INK, true);
        editBtn.setPadding(dp(6), dp(4), dp(6), dp(4));
        editBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                FlipAnimator.begin(body, 220L);
                editorWrap.setVisibility(editorWrap.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            }
        });
        actRow.addView(editBtn);

        actRow.addView(text(" · ", 13f, FAINT, false));
        TextView smpBtn = text("Sample 5y", 13f, INK, true);
        smpBtn.setPadding(dp(6), dp(4), dp(6), dp(4));
        smpBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                seedSampleProfileAndResume();
                FlipAnimator.begin(body, 240L);
                renderProfileTab(false);
                showUndo("Loaded sample 5y SWE resume", null);
            }
        });
        actRow.addView(smpBtn);

        if (!empty(resumeText) || !empty(resumePdfName)) {
            actRow.addView(text(" · ", 13f, FAINT, false));
            TextView clrLink = text("Clear", 13f, CORAL, true);
            clrLink.setPadding(dp(6), dp(4), dp(4), dp(4));
            clrLink.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.dismissThud(v);
                    resumeText = "";
                    resumePdfName = "";
                    resumePdfPages = 0;
                    File pdfFile = new File(getFilesDir(), "profile-resume.pdf");
                    if (pdfFile.exists()) pdfFile.delete();
                    prefs.edit().putString("resumeText", "").putString("resumePdfName", "").putInt("resumePdfPages", 0).apply();
                    FlipAnimator.begin(body, 220L);
                    renderProfileTab(false);
                }
            });
            actRow.addView(clrLink);
        }
        asv.addView(actRow);
        body.addView(asv);
        body.addView(editorialHairline());

        // Collapsible Inline Text Editor
        LinearLayout.LayoutParams ewLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ewLp.topMargin = dp(12);
        final EditText rEdit = new EditText(this);
        rEdit.setHint("Paste your plain-text resume here for live formatting preview, ATS scan & AI detector checks…");
        rEdit.setText(resumeText);
        rEdit.setTextColor(INK);
        rEdit.setHintTextColor(FAINT);
        rEdit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        rEdit.setGravity(Gravity.TOP | Gravity.LEFT);
        rEdit.setMinLines(6);
        rEdit.setMaxLines(12);
        rEdit.setPadding(dp(14), dp(12), dp(14), dp(12));
        rEdit.setBackground(matteBox(false, dp(10)));
        editorWrap.addView(rEdit);

        LinearLayout edActs = new LinearLayout(this);
        edActs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams eaLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eaLp.topMargin = dp(10);
        TextView saveR = text("Save & Render Preview", 13.5f, colSapphire(), true);
        saveR.setGravity(Gravity.CENTER);
        saveR.setBackground(litCapsule(false));
        attachPressSpring(saveR);
        saveR.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                hideKeyboard(rEdit);
                resumeText = rEdit.getText().toString().trim();
                prefs.edit().putString("resumeText", resumeText).apply();
                FlipAnimator.begin(body, 240L);
                renderProfileTab(false);
            }
        });
        edActs.addView(saveR, new LinearLayout.LayoutParams(0, dp(40), 1f));
        TextView hideEd = text("Done", 13f, MUTED, true);
        hideEd.setGravity(Gravity.CENTER);
        hideEd.setPadding(dp(14), 0, dp(6), 0);
        hideEd.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                hideKeyboard(rEdit);
                FlipAnimator.begin(body, 200L);
                editorWrap.setVisibility(View.GONE);
            }
        });
        edActs.addView(hideEd, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40)));
        editorWrap.addView(edActs, eaLp);
        body.addView(editorWrap, ewLp);

        // Preview Mode Switcher when PDF is attached
        final File pdfFile = new File(getFilesDir(), "profile-resume.pdf");
        final boolean hasPdf = !empty(resumePdfName) && pdfFile.exists();
        if (hasPdf) {
            TextView pdfMeta = text("PDF Attached: " + resumePdfName + " · " + resumePdfPages + (resumePdfPages == 1 ? " page" : " pages"),
                12f, colEmerald(), true);
            LinearLayout.LayoutParams pmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pmLp.topMargin = dp(12); pmLp.bottomMargin = dp(8);
            body.addView(pdfMeta, pmLp);
            body.addView(filterPillGrid(new String[][]{
                {"editorial", "Editorial Preview"}, {"pdf", "PDF Pages (" + resumePdfPages + ")"}
            }, profilePreviewMode, new java.util.function.Consumer<String>() {
                public void accept(String k) {
                    if (k.equals(profilePreviewMode)) return;
                    profilePreviewMode = k;
                    FlipAnimator.begin(body, 220L);
                    renderProfileTab(false);
                }
            }));
        }

        if ("pdf".equals(profilePreviewMode) && hasPdf) {
            final LinearLayout pdfCol = new LinearLayout(this);
            pdfCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams pcLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            pcLp.topMargin = dp(14);
            body.addView(pdfCol, pcLp);
            TextView loadingPdf = text("Rendering high-DPI PDF pages…", 13f, MUTED, false);
            pdfCol.addView(loadingPdf);
            bgIo.execute(new Runnable() {
                public void run() {
                    final List<android.graphics.Bitmap> bmps = new ArrayList<>();
                    try (android.os.ParcelFileDescriptor pfd = android.os.ParcelFileDescriptor.open(pdfFile, android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                         android.graphics.pdf.PdfRenderer pr = new android.graphics.pdf.PdfRenderer(pfd)) {
                        int count = Math.min(3, pr.getPageCount());
                        int targetW = Math.min(1200, Math.max(720, getResources().getDisplayMetrics().widthPixels - dp(48)));
                        for (int pi = 0; pi < count; pi++) {
                            android.graphics.pdf.PdfRenderer.Page page = pr.openPage(pi);
                            int pw = Math.max(1, page.getWidth());
                            int ph = Math.max(1, page.getHeight());
                            int bh = Math.round(targetW * ((float) ph / (float) pw));
                            android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(targetW, bh, android.graphics.Bitmap.Config.ARGB_8888);
                            bmp.eraseColor(0xFFFFFFFF);
                            page.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                            page.close();
                            bmps.add(bmp);
                        }
                    } catch (Throwable ignored) {}
                    main.post(new Runnable() {
                        public void run() {
                            if (destroyed) return;
                            pdfCol.removeAllViews();
                            if (bmps.isEmpty()) {
                                pdfCol.addView(text("Could not render PDF preview.", 13.5f, CORAL, false));
                                return;
                            }
                            for (int bi = 0; bi < bmps.size(); bi++) {
                                TextView pLbl = sectionLabel("PAGE " + (bi + 1));
                                LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                                plp.topMargin = bi > 0 ? dp(14) : 0; plp.bottomMargin = dp(6);
                                pdfCol.addView(pLbl, plp);
                                ImageView iv = new ImageView(MainActivity.this);
                                iv.setAdjustViewBounds(true);
                                iv.setImageBitmap(bmps.get(bi));
                                iv.setBackground(panel(0xFFFFFFFF, STROKE_HI, dp(12), dp(1)));
                                iv.setClipToOutline(true);
                                pdfCol.addView(iv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                            }
                        }
                    });
                }
            });
            return;
        }

        // Frameless Editorial Resume Preview (zero boxy rounded-rectangle container)
        if (empty(resumeText)) {
            TextView emp = text("Tap Sample 5y or Import PDF/TXT above to preview your formatted resume.", 13.5f, MUTED, false);
            emp.setPadding(0, dp(20), 0, dp(12));
            body.addView(emp);
            return;
        }

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(2), dp(6), dp(2), dp(8));
        LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shLp.topMargin = dp(10);

        // Quick Document Stats Bar
        LinearLayout docStats = new LinearLayout(this);
        docStats.setOrientation(LinearLayout.HORIZONTAL);
        docStats.setGravity(Gravity.CENTER_VERTICAL);
        docStats.addView(text("DOCUMENT PREVIEW", 10.5f, colSapphire(), true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView wcV = text(audit.wordCount + "w · " + audit.bulletCount + " bullets · " + audit.metricPct + "% quantified",
            11.5f, MUTED, false);
        wcV.setFontFeatureSettings("tnum");
        docStats.addView(wcV);
        sheet.addView(docStats);
        View hr0 = editorialHairline();
        LinearLayout.LayoutParams hr0p = (LinearLayout.LayoutParams) hr0.getLayoutParams();
        hr0p.topMargin = dp(8); hr0p.bottomMargin = dp(12);
        hr0.setLayoutParams(hr0p);
        sheet.addView(hr0);

        List<ProfileEngine.ResumeSection> sections = ProfileEngine.parseSections(resumeText);
        for (int si = 0; si < sections.size(); si++) {
            ProfileEngine.ResumeSection sec = sections.get(si);
            if ("HEADER".equals(sec.heading)) {
                for (int li = 0; li < sec.lines.size(); li++) {
                    String ln = sec.lines.get(li);
                    TextView tv = text(ln, li == 0 ? 20f : 12.5f, li == 0 ? INK : MUTED, li == 0);
                    if (li == 0) tv.setLetterSpacing(-0.025f);
                    sheet.addView(tv);
                }
                if (!empty(githubUrl) || !empty(linkedinUrl)) {
                    StringBuilder links = new StringBuilder();
                    if (!empty(githubUrl)) links.append(ProfileEngine.normalizeGithubUrl(githubUrl).replace("https://", ""));
                    if (!empty(linkedinUrl)) {
                        if (links.length() > 0) links.append(" · ");
                        links.append(ProfileEngine.normalizeLinkedinUrl(linkedinUrl).replace("https://www.", ""));
                    }
                    TextView lks = text(links.toString(), 11.5f, colSapphire(), true);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = dp(4);
                    sheet.addView(lks, lp);
                }
            } else {
                TextView hLbl = text(sec.heading, 11f, colSapphire(), true);
                hLbl.setLetterSpacing(0.11f);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hlp.topMargin = dp(16); hlp.bottomMargin = dp(4);
                sheet.addView(hLbl, hlp);
                sheet.addView(editorialHairline());

                for (String ln : sec.lines) {
                    boolean isBullet = ln.startsWith("-") || ln.startsWith("*") || ln.startsWith("•") || ln.startsWith("–");
                    boolean isRoleHdr = !isBullet && (ln.contains("·") || ln.contains("|") || ln.matches(".*\\b20\\d{2}\\b.*"));
                    String disp = isBullet ? ("•  " + ln.replaceFirst("^[-*•–]+\\s*", "").trim()) : ln;
                    TextView tv = text("", isRoleHdr ? 14f : 13.2f, isRoleHdr ? INK : DESC_TEXT, isRoleHdr);
                    tv.setText(isRoleHdr ? disp : highlightResumeMetrics(disp));
                    tv.setLineSpacing(dp(2.5f), 1.0f);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.topMargin = isRoleHdr ? dp(9) : dp(5);
                    if (isBullet) tv.setPadding(dp(4), 0, 0, 0);
                    sheet.addView(tv, lp);
                }
            }
        }
        body.addView(sheet, shLp);
    }

    private void renderProfileAuditLens(final LinearLayout body, ProfileEngine.AuditResult audit) {
        // Refresh Target Pool (Saved + top Radar leads)
        auditTargetPool.clear();
        for (Lead l : allLeads) {
            if (saved.contains(l.id) && "gig".equals(l.type)) auditTargetPool.add(l);
            if (auditTargetPool.size() >= 8) break;
        }
        for (Lead l : renderedLeads) {
            if (!auditTargetPool.contains(l) && "gig".equals(l.type)) auditTargetPool.add(l);
            if (auditTargetPool.size() >= 14) break;
        }
        Lead activeTgt = activeAuditLead();
        String targetLabel = activeTgt != null
            ? ((empty(activeTgt.company) ? activeTgt.source : activeTgt.company) + " · " + cleanDisplayTitle(activeTgt))
            : "General US SWE Market";

        body.addView(editorialChevronRow("Benchmark Against", targetLabel, colSapphire(), new Runnable() {
            public void run() {
                List<String> names = new ArrayList<>();
                names.add("General US SWE Market (All Roles)");
                for (Lead tl : auditTargetPool) {
                    String co = empty(tl.company) ? tl.source : tl.company;
                    names.add(co + " — " + cleanDisplayTitle(tl));
                }
                showSpatialActionSheet("Select Audit Benchmark", names.toArray(new String[0]), auditTargetIdx + 1, new java.util.function.Consumer<Integer>() {
                    public void accept(Integer idx) {
                        auditTargetIdx = idx - 1;
                        renderProfileTab(false);
                    }
                });
            }
        }));
        body.addView(editorialHairline());

        if (empty(resumeText)) {
            TextView emp = text("No resume text loaded yet.\nLoad a Sample 5y resume or paste yours to run ATS & AI Detection checks.", 14f, MUTED, false);
            emp.setPadding(0, dp(24), 0, dp(16));
            body.addView(emp);
            TextView smp = button("Load Sample 5y Resume & Run Audit", false);
            smp.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    confirmTap(v);
                    seedSampleProfileAndResume();
                    renderProfileTab(true);
                }
            });
            body.addView(smp, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
            return;
        }

        // Dual Custom Canvas Radial Score Gauges
        LinearLayout heroRow = new LinearLayout(this);
        heroRow.setOrientation(LinearLayout.HORIZONTAL);
        heroRow.setPadding(0, dp(12), 0, dp(8));

        int atsColInt = audit.atsScore >= 80 ? colEmerald() : (audit.atsScore >= 60 ? colGold() : CORAL);
        InsightsChartViews.ScoreArcView atsArc = new InsightsChartViews.ScoreArcView(
            this, audit.atsScore, audit.atsScore + "%", "ATS Readiness", atsColInt, lightMode);
        LinearLayout.LayoutParams acLp = new LinearLayout.LayoutParams(0, dp(118), 1f);
        acLp.rightMargin = dp(6);
        heroRow.addView(atsArc, acLp);

        int aiColInt = audit.humanScore >= 75 ? colEmerald() : (audit.humanScore >= 50 ? colGold() : CORAL);
        InsightsChartViews.ScoreArcView aiArc = new InsightsChartViews.ScoreArcView(
            this, audit.humanScore, audit.humanScore + "%", "Human (" + audit.aiRiskPct + "% AI)", aiColInt, lightMode);
        LinearLayout.LayoutParams hcLp = new LinearLayout.LayoutParams(0, dp(118), 1f);
        hcLp.leftMargin = dp(6);
        heroRow.addView(aiArc, hcLp);
        body.addView(heroRow);

        InsightsChartViews.ProportionSplitBarView ratioBar = new InsightsChartViews.ProportionSplitBarView(
            this,
            new float[]{Math.max(1, audit.matchedKeywords.size()), Math.max(0, audit.missingKeywords.size()), Math.max(0, audit.aiClichesFound.size() * 2)},
            new String[]{"Matched (" + audit.matchedKeywords.size() + ")", "Missing (" + audit.missingKeywords.size() + ")", "AI Tells (" + audit.aiClichesFound.size() + ")"},
            new int[]{colEmerald(), colGold(), CORAL}, lightMode);
        LinearLayout.LayoutParams rbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        rbLp.bottomMargin = dp(12);
        body.addView(ratioBar, rbLp);

        // ATS Checks Ledger (Tap any check to FLIP-expand advice!)
        TextView atsLbl = sectionLabel("ATS PARSER & READINESS CHECKS (TAP TO EXPAND)");
        LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alLp.topMargin = dp(8); alLp.bottomMargin = dp(6);
        body.addView(atsLbl, alLp);
        body.addView(editorialHairline());
        for (ProfileEngine.CheckItem item : audit.atsChecks) {
            body.addView(auditCheckRow(body, item));
            body.addView(editorialHairline());
        }

        // Missing Keywords Quick Add / Gap Chips
        if (!audit.missingKeywords.isEmpty()) {
            TextView missLbl = sectionLabel("MISSING KEYWORDS (TAP TO ADD TO SKILLS)");
            LinearLayout.LayoutParams mlLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mlLp.topMargin = dp(18); mlLp.bottomMargin = dp(8);
            body.addView(missLbl, mlLp);
            HorizontalScrollView msv = new HorizontalScrollView(this);
            msv.setHorizontalScrollBarEnabled(false);
            LinearLayout mRow = new LinearLayout(this);
            mRow.setOrientation(LinearLayout.HORIZONTAL);
            for (final String kw : audit.missingKeywords) {
                TextView mc = text("+ " + kw, 12f, colGold(), true);
                mc.setPadding(dp(11), dp(6), dp(11), dp(6));
                mc.setBackground(matteChip());
                mc.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        haptics.tick(v);
                        addSkill(kw);
                        FlipAnimator.pop(v);
                        showUndo("Added \"" + kw + "\" to tracked skills", null);
                    }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(6);
                mRow.addView(mc, lp);
            }
            msv.addView(mRow);
            body.addView(msv);
        }

        // AI Detector & Humanizer Checks Ledger
        TextView aiLbl = sectionLabel("AI DETECTOR & HUMAN AUTHENTICITY CHECKS");
        LinearLayout.LayoutParams ailLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ailLp.topMargin = dp(20); ailLp.bottomMargin = dp(6);
        body.addView(aiLbl, ailLp);
        body.addView(editorialHairline());
        for (ProfileEngine.CheckItem item : audit.aiChecks) {
            body.addView(auditCheckRow(body, item));
            body.addView(editorialHairline());
        }

        if (!audit.aiClichesFound.isEmpty()) {
            TextView clLbl = sectionLabel("FLAGGED AI PHRASES TO REWRITE");
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(16); clp.bottomMargin = dp(8);
            body.addView(clLbl, clp);
            HorizontalScrollView csv = new HorizontalScrollView(this);
            csv.setHorizontalScrollBarEnabled(false);
            LinearLayout cRow = new LinearLayout(this);
            cRow.setOrientation(LinearLayout.HORIZONTAL);
            for (String ph : audit.aiClichesFound) {
                TextView cc = text(ph, 12f, CORAL, true);
                cc.setPadding(dp(10), dp(5), dp(10), dp(5));
                cc.setBackground(matteChip());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(6);
                cRow.addView(cc, lp);
            }
            csv.addView(cRow);
            body.addView(csv);
        }
    }

    private View auditCheckRow(final LinearLayout animRoot, ProfileEngine.CheckItem item) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(0, dp(12), 0, dp(12));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);

        int stColor = "PASS".equals(item.status) ? colEmerald() : ("WARN".equals(item.status) ? colGold() : CORAL);
        String stWord = "PASS".equals(item.status) ? "Pass" : ("WARN".equals(item.status) ? "Warn" : "Issue");
        View dot = new View(this);
        GradientDrawable dBg = new GradientDrawable();
        dBg.setShape(GradientDrawable.OVAL);
        dBg.setColor(stColor);
        dot.setBackground(dBg);
        LinearLayout.LayoutParams dDotLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        dDotLp.rightMargin = dp(12);
        hdr.addView(dot, dDotLp);

        LinearLayout txtCol = new LinearLayout(this);
        txtCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout titleLine = new LinearLayout(this);
        titleLine.setOrientation(LinearLayout.HORIZONTAL);
        titleLine.setGravity(Gravity.CENTER_VERTICAL);
        titleLine.addView(text(item.title, 14.5f, INK, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView stTxt = text(stWord, 11.5f, stColor, true);
        stTxt.setPadding(dp(8), 0, dp(6), 0);
        titleLine.addView(stTxt);
        txtCol.addView(titleLine);
        txtCol.addView(text(item.summary, 12f, MUTED, false));
        hdr.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final TextView chev = text("›", 18f, FAINT, false);
        hdr.addView(chev);
        wrap.addView(hdr);

        final TextView detailTv = text(item.detail, 12.5f, DESC_TEXT, false);
        detailTv.setLineSpacing(dp(2.5f), 1.0f);
        detailTv.setVisibility(View.GONE);
        chev.setRotation(0f);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = dp(8);
        wrap.addView(detailTv, dLp);

        wrap.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                boolean open = detailTv.getVisibility() != View.VISIBLE;
                FlipAnimator.begin(animRoot, 220L);
                detailTv.setVisibility(open ? View.VISIBLE : View.GONE);
                chev.animate().rotation(open ? 90f : 0f).setDuration(200L).start();
            }
        });
        return wrap;
    }

    private FrameLayout buildSourcesTab() {
        FrameLayout wrap = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), 0, dp(20), 0);
        wrap.addView(col, matchFrame());

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, dp(10), 0, dp(12));

        FrameLayout backOrb = new FrameLayout(this);
        backOrb.setBackground(framelessHover(8));
        backOrb.setClickable(true);
        attachPressSpring(backOrb);
        backOrb.addView(icon("back", INK, dp(18)), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        backOrb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                switchTab("profile", true);
            }
        });
        LinearLayout.LayoutParams boLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        boLp.rightMargin = dp(12);
        header.addView(backOrb, boLp);

        LinearLayout hTxt = new LinearLayout(this);
        hTxt.setOrientation(LinearLayout.VERTICAL);
        TextView setT = text("Settings", 24, INK, true);
        setT.setLetterSpacing(-0.03f);
        hTxt.addView(setT);
        hTxt.addView(text("Appearance, GI backdrop, profile & sources", 12.5f, MUTED, false));
        header.addView(hTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView scanNow = text("Refresh", 13f, THEME_PRIMARY, true);
        scanNow.setPadding(dp(10), dp(8), dp(2), dp(8));
        scanNow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmTap(v); refresh(); }
        });
        header.addView(scanNow);
        col.addView(header);

        ScrollView sv = new ScrollView(this);
        sourcesScrollView = sv;
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(26));
        sv.setClipToPadding(false);
        sourcesBody = new LinearLayout(this);
        sourcesBody.setOrientation(LinearLayout.VERTICAL);
        sourcesBody.setPadding(0, dp(4), 0, dp(136));
        sv.addView(sourcesBody, new ScrollView.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return wrap;
    }

    private LinearLayout buildBottomNav() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(8), dp(6), dp(8), dp(6));
        bar.setBackgroundColor(Color.TRANSPARENT);

        navTabs.clear();
        String[][] tabs = {
            {"radar", "radar", "Radar"},
            {"viewed", "eye", "Viewed"},
            {"saved", "bookmark-fill", "Saved"},
            {"insights", "chart", "Insights"},
            {"profile", "person", "Profile"}
        };
        for (final String[] t : tabs) {
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setPadding(dp(4), dp(6), dp(4), dp(6));
            item.setTag(t[0]);
            item.setClickable(true);

            ImageView iv = icon(t[1], MUTED, dp(20));
            iv.setTag("icon");
            item.addView(iv, new LinearLayout.LayoutParams(dp(20), dp(20)));

            TextView lbl = text(t[2], 10f, MUTED, true);
            lbl.setTag("label");
            lbl.setSingleLine(true);
            lbl.setLetterSpacing(0.04f);
            LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            llp.topMargin = dp(2);
            item.addView(lbl, llp);

            item.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (!activeTab.equals(t[0])) {
                        haptics.tick(v);
                        RadarSpring.pop(v, 0.90f);
                        switchTab(t[0], true);
                    } else if ("radar".equals(t[0]) && feedListView != null) {
                        haptics.tick(v);
                        feedListView.smoothScrollToPosition(0);
                    }
                }
            });
            bar.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            navTabs.put(t[0], item);
        }
        return bar;
    }

    private int tabOrder(String t) {
        if ("radar".equals(t)) return 0;
        if ("viewed".equals(t)) return 1;
        if ("saved".equals(t)) return 2;
        if ("insights".equals(t)) return 3;
        if ("profile".equals(t)) return 4;
        return 5;
    }

    private void switchTab(String tab, boolean animate) {
        String oldTab = activeTab;
        int dir = tabOrder(tab) >= tabOrder(oldTab) ? 1 : -1;
        View prevView = "radar".equals(oldTab) ? radarTabView
            : ("viewed".equals(oldTab) ? viewedTabView
            : ("saved".equals(oldTab) ? savedTabView
            : ("insights".equals(oldTab) ? insightsTabView
            : ("profile".equals(oldTab) ? profileTabView : sourcesTabView))));
        activeTab = tab;
        hideKeyboard(searchInput);

        View shown = "radar".equals(tab) ? radarTabView
            : ("viewed".equals(tab) ? viewedTabView
            : ("saved".equals(tab) ? savedTabView
            : ("insights".equals(tab) ? insightsTabView
            : ("profile".equals(tab) ? profileTabView : sourcesTabView))));

        View[] allTabs = {radarTabView, viewedTabView, savedTabView, insightsTabView, profileTabView, sourcesTabView};
        for (View tv : allTabs) {
            if (tv != null && tv != shown && !(animate && tv == prevView)) {
                tv.animate().cancel();
                tv.setVisibility(View.GONE);
                tv.setAlpha(1f);
                tv.setTranslationX(0f);
            }
        }
        if (animate && prevView != null && prevView != shown) {
            FlipAnimator.crossSlideTabs(prevView, shown, dir, dp(24));
        } else if (shown != null) {
            shown.animate().cancel();
            shown.setAlpha(1f);
            shown.setTranslationX(0f);
            shown.setVisibility(View.VISIBLE);
        }
        if ("viewed".equals(tab)) renderViewedTab(!animate);
        else if ("saved".equals(tab)) renderSavedTab(!animate);
        else if ("insights".equals(tab)) renderInsightsTab(!animate);
        else if ("profile".equals(tab)) renderProfileTab(!animate);
        else if ("sources".equals(tab)) renderSourcesTab(!animate);
        updateBottomNavVisuals();
        if (navGlassLens != null) navGlassLens.requestRefresh();
    }

    private void animateNavThumb(final boolean animate) {
        if (navThumb == null || bottomNavBar == null) return;
        if ("sources".equals(activeTab)) {
            if (animate) navThumb.animate().alpha(0f).setDuration(160L).start();
            else navThumb.setAlpha(0f);
            return;
        }
        final View activeItem = navTabs.get(activeTab);
        if (activeItem == null) return;
        navThumb.animate().alpha(1f).setDuration(180L).start();
        bottomNavBar.post(new Runnable() {
            public void run() {
                int w = activeItem.getWidth();
                if (w <= 0) return;
                int targetW = Math.max(dp(48), w - dp(4));
                if (navThumb.getLayoutParams().width != targetW) {
                    navThumb.getLayoutParams().width = targetW;
                    navThumb.requestLayout();
                }
                float targetX = activeItem.getLeft() + (w - targetW) * 0.5f - dp(8);
                if (animate && navThumb.isAttachedToWindow()) {
                    navThumb.animate().cancel();
                    navThumb.setAlpha(1f);
                    RadarSpring.springTranslate(navThumb, targetX, 0f, 520f, 34f);
                } else {
                    navThumb.setTranslationX(targetX);
                }
            }
        });
    }

    private void updateBottomNavVisuals() {
        animateNavThumb(true);
        for (Map.Entry<String, View> e : navTabs.entrySet()) {
            boolean on = activeTab.equals(e.getKey());
            LinearLayout item = (LinearLayout) e.getValue();
            item.setBackground(null);
            ImageView iv = (ImageView) item.findViewWithTag("icon");
            TextView lbl = (TextView) item.findViewWithTag("label");
            if (iv != null && iv.getDrawable() instanceof Icon) {
                ((Icon) iv.getDrawable()).setColor(on ? INK : FAINT);
            }
            if (lbl != null) {
                lbl.setTextColor(on ? INK : FAINT);
                if ("viewed".equals(e.getKey())) {
                    lbl.setText("Viewed");
                } else if ("saved".equals(e.getKey())) {
                    int cnt = saved.size();
                    lbl.setText("Saved");
                } else if ("viewed".equals(e.getKey())) {
                    int cnt = Math.max(seen.size(), seenUrls.size());
                    lbl.setText("Viewed");
                }
            }
        }
    }

    /** Single calm, high-contrast strip combining Category + 1-tap US/Remote/Type/Comp filters. */
    private int activeFilterCount() {
        int n = 0;
        if (remoteOnlyFilter) n++;
        if (usOnlyFilter) n++;
        if (bonusEquityOnly) n++;
        if (freshOnly) n++;
        if (!"all".equals(levelFilter)) n++;
        if (minPayFilter > 0) n++;
        if (maxAgeDays > 0) n++;
        if ("seen".equals(filter)) n++;
        if (!"score".equals(sort)) n++;
        return n;
    }

    private void pulseFeedTransition() {
        if (feedListView == null) return;
        feedListView.animate().cancel();
        feedListView.setTranslationY(dp(8));
        feedListView.setAlpha(0.35f);
        feedListView.animate().translationY(0f).alpha(1f)
            .setDuration(200L)
            .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f))
            .withLayer().start();
    }

    private int filterOrder(String f) {
        if ("foryou".equals(f)) return 0;
        if ("justposted".equals(f)) return 1;
        if ("bounty".equals(f)) return 2;
        return 3;
    }

    private void rebuildCategoryChips() {
        if (categoryChipRow == null) return;
        categoryChipRow.removeAllViews();

        String[][] segs = {
            {"foryou", "For You"},
            {"justposted", "New"},
            {"bounty", "Bounties"},
            {"all", "All"}
        };
        for (final String[] seg : segs) {
            boolean active = filter.equals(seg[0]);
            TextView tab = text(seg[1], 13.5f, active ? INK : MUTED, active);
            tab.setGravity(Gravity.CENTER);
            tab.setLetterSpacing(-0.01f);
            if (active && segThumb != null) {
                final TextView activeSegView = tab;
                categoryChipRow.post(new Runnable() {
                    public void run() {
                        FlipAnimator.slideThumb(segThumb, activeSegView, 0, true);
                    }
                });
            }
            tab.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (filter.equals(seg[0])) return;
                    haptics.tick(v);
                    int dir = filterOrder(seg[0]) >= filterOrder(filter) ? 1 : -1;
                    filter = seg[0];
                    renderLimit = PAGE_SIZE;
                    rebuildCategoryChips();
                    render();
                    FlipAnimator.directionalSlide(feedListView, dir, dp(22), 210L);
                }
            });
            categoryChipRow.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
        }

        // Update top-lit Filters capsule
        int nActive = activeFilterCount();
        if (filterPillBtn != null) {
            if (nActive > 0) {
                filterPillBtn.setText(String.valueOf(nActive));
                filterPillBtn.setVisibility(View.VISIBLE);
            } else {
                filterPillBtn.setVisibility(View.GONE);
            }
        }

        if (activeFilterBar != null) {
            java.util.Map<String, android.graphics.Rect> firstChips = FlipAnimator.captureKeyedBounds(activeFilterBar);
            activeFilterBar.removeAllViews();
            List<Object[]> chips = new ArrayList<>();
            if ("seen".equals(filter)) chips.add(new Object[]{"Viewed", new Runnable() { public void run() { filter = "foryou"; rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (remoteOnlyFilter) chips.add(new Object[]{"Remote", new Runnable() { public void run() { remoteOnlyFilter = false; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (usOnlyFilter) chips.add(new Object[]{"US Only", new Runnable() { public void run() { usOnlyFilter = false; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (bonusEquityOnly) chips.add(new Object[]{"Equity / Bonus", new Runnable() { public void run() { bonusEquityOnly = false; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (freshOnly) chips.add(new Object[]{"≤ 14d", new Runnable() { public void run() { freshOnly = false; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (!"all".equals(levelFilter)) chips.add(new Object[]{levelFilter.substring(0,1).toUpperCase(Locale.US) + levelFilter.substring(1), new Runnable() { public void run() { levelFilter = "all"; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (maxAgeDays > 0) chips.add(new Object[]{(maxAgeDays == 1 ? "24h" : ("≤ " + maxAgeDays + "d")), new Runnable() { public void run() { maxAgeDays = 0; insightsCacheKey = ""; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (minPayFilter > 0) chips.add(new Object[]{"$" + fmtK(minPayFilter) + "+", new Runnable() { public void run() { minPayFilter = 0; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }});
            if (!"match".equals(sort) && !"score".equals(sort) && !empty(sort)) { String sLbl = "recent".equals(sort) ? "Newest" : ("pay".equals(sort) ? "Base Pay" : ("tc".equals(sort) ? "Est. TC" : "Company A–Z")); chips.add(new Object[]{sLbl, new Runnable() { public void run() { sort = "match"; persistFilterPrefs(); rebuildCategoryChips(); renderWithFlip(250L); } }}); }

            activeFilterBar.setVisibility(chips.isEmpty() ? View.GONE : View.VISIBLE);
            for (final Object[] ch : chips) {
                TextView pV = text(ch[0] + "  ×", 12, INK, true);
                FlipAnimator.setKey(pV, "chip:" + ch[0]);
                pV.setPadding(dp(12), dp(5), dp(12), dp(5));
                pV.setBackground(matteChip());
                pV.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { haptics.tick(v); ((Runnable) ch[1]).run(); }
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(6);
                activeFilterBar.addView(pV, lp);
            }
            if (chips.size() >= 2) {
                TextView clr = text("Clear", 12, MUTED, true);
                FlipAnimator.setKey(clr, "chip:__clear");
                clr.setPadding(dp(8), dp(5), dp(8), dp(5));
                clr.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        haptics.tick(v);
                        remoteOnlyFilter = false; usOnlyFilter = false; bonusEquityOnly = false;
                        freshOnly = false; levelFilter = "all"; minPayFilter = 0; maxAgeDays = 0; sort = "match";
                        if ("seen".equals(filter)) filter = "foryou";
                        persistFilterPrefs();
                        rebuildCategoryChips();
                        renderWithFlip(250L);
                    }
                });
                activeFilterBar.addView(clr);
            }
            if (!firstChips.isEmpty()) FlipAnimator.playKeyedFlip(activeFilterBar, firstChips, 230L);
        }
    }

    private View inlineToggle(String label, boolean on, int activeColor, final Runnable onTap) {
        TextView t = text(label, 12, on ? INK : MUTED, on);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(6), dp(10), dp(6));
        if (on) t.setBackground(panel(PANEL_2, STROKE_HI, dp(14), 1));
        t.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { haptics.tick(v); onTap.run(); }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(30));
        lp.rightMargin = dp(4);
        t.setLayoutParams(lp);
        return t;
    }

    private void rebuildQuickFilters() { rebuildCategoryChips(); }

    private void hideKeyboard(View v) {
        if (v == null) return;
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private void addSkill(String raw) {
        boolean changed = false;
        for (String s : raw.split("[,\\n]")) {
            s = s.trim();
            if (s.length() > 1 && !skillsList.contains(s)) { skillsList.add(s); changed = true; }
        }
        if (changed) {
            saveSkills();
            if (skillsCountBadge != null) skillsCountBadge.setText(String.valueOf(skillsList.size()));
            rescoreAndRender();
        }
    }

    private void saveSkills() {
        prefs.edit().putString("skillsCsv", join(skillsList, ",")).apply();
        if (skillsCountBadge != null) skillsCountBadge.setText(String.valueOf(skillsList.size()));
    }

    // ------------------------------------------------------------ fetch ----

    private void refresh() {
        // Keep current feed stable while scanning in the background (no random row jumping!)
        if (loading || destroyed) return;
        loading = true;
        spinRefresh(true);
        if (backdrop != null) backdrop.setScanning(true);
        final List<Source> sourcesSnapshot = buildSources(false);
        final Set<String> knownSnapshot = new HashSet<>(known);
        status.setText("Scanning " + sourcesSnapshot.size() + " live sources…");
        refreshExec.execute(new Runnable() {
            public void run() {
                final List<Lead> leads = new CopyOnWriteArrayList<>();
                final Map<String, String> stats = Collections.synchronizedMap(new LinkedHashMap<String, String>());
                final java.util.concurrent.atomic.AtomicLong lastStreamMs = new java.util.concurrent.atomic.AtomicLong(0);
                final java.util.concurrent.atomic.AtomicInteger donePacks = new java.util.concurrent.atomic.AtomicInteger(0);
                final java.util.concurrent.atomic.AtomicBoolean streamedUpgrade = new java.util.concurrent.atomic.AtomicBoolean(false);
                ExecutorService pool = Executors.newFixedThreadPool(Math.min(24, sourcesSnapshot.size() + 1));
                activeFetchPool = pool;
                final CountDownLatch latch = new CountDownLatch(sourcesSnapshot.size());
                for (final Source s : sourcesSnapshot) {
                    pool.submit(new Runnable() {
                        public void run() {
                            List<Lead> local = new ArrayList<>();
                            try {
                                s.fetch(local);
                                leads.addAll(local);
                                stats.put(s.id, local.size() + " leads");
                            } catch (Throwable t) {
                                stats.put(s.id, "error");
                                android.util.Log.w("OppRadar", "src " + s.id + " failed: " + t);
                            } finally {
                                int finished = donePacks.incrementAndGet();
                                long nowMs = System.currentTimeMillis();
                                if (!destroyed && finished < sourcesSnapshot.size()
                                        && (lastStreamMs.get() == 0 || nowMs - lastStreamMs.get() > 900) && leads.size() > 10) {
                                    lastStreamMs.set(nowMs);
                                    final int fCnt = finished;
                                    final int liveCnt = leads.size();
                                    main.post(new Runnable() {
                                        public void run() {
                                            if (destroyed || isFinishing() || !loading) return;
                                            // Stream immediately on cold empty start OR as soon as Mega-Index batch materially expands cache
                                            if (allLeads.isEmpty() || (liveCnt >= Math.max(1000, allLeads.size() + 250) && streamedUpgrade.compareAndSet(false, true))) {
                                                List<Lead> snap = new ArrayList<>(leads);
                                                if (!allLeads.isEmpty()) snap.addAll(allLeads);
                                                dedupe(snap);
                                                allLeads.clear();
                                                allLeads.addAll(snap);
                                                rescoreAndRender();
                                                if ("insights".equals(activeTab)) renderInsightsTab(false);
                                                if (snap.size() >= 100) saveCachedLeadsAsync(new ArrayList<>(snap));
                                            }
                                            status.setText("Scanning (" + fCnt + "/" + sourcesSnapshot.size() + ") · " + liveCnt + " fetched…");
                                        }
                                    });
                                }
                                latch.countDown();
                            }
                        }
                    });
                }
                try { latch.await(28, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
                pool.shutdownNow();
                if (activeFetchPool == pool) activeFetchPool = null;
                if (destroyed) return;

                final List<Lead> merged = new ArrayList<>(leads);
                dedupe(merged);
                int fresh = 0;
                long now = System.currentTimeMillis();
                final List<String> newIds = new ArrayList<>();
                for (Lead l : merged) {
                    l.firstSeenAt = now;
                    l.isNew = !knownSnapshot.contains(l.id);
                    if (l.isNew) fresh++;
                    newIds.add(l.id);
                }
                final int freshCount = fresh;
                final Map<String, String> statsCopy;
                synchronized (stats) {
                    statsCopy = new LinkedHashMap<>(stats);
                }

                main.post(new Runnable() {
                    public void run() {
                        if (destroyed || isFinishing()) return;
                        known.addAll(newIds);
                        capAndSave("known", known, 8000);
                        seenFilterSet = new LinkedHashSet<>(seen);
                        renderLimit = PAGE_SIZE;
                        // Non-destructive merge: keep cached leads from any source that timed out this cycle (prune >90d old)
                        long keepCutoff = System.currentTimeMillis() - 90L * 86400000L;
                        List<Lead> combined = new ArrayList<>(merged);
                        for (Lead oldL : allLeads) {
                            if (oldL != null && (oldL.postedAt <= 0 || oldL.postedAt >= keepCutoff)) {
                                combined.add(oldL);
                            }
                        }
                        dedupe(combined);
                        allLeads.clear();
                        allLeads.addAll(combined);
                        sourceStatus.clear();
                        sourceStatus.putAll(statsCopy);
                        loading = false;
                        newCount = freshCount;
                        spinRefresh(false);
                        if (backdrop != null) backdrop.setScanning(false);
                        haptics.scanComplete(rootShell);
                        int errs = 0;
                        for (String v : statsCopy.values()) if ("error".equals(v)) errs++;
                        String msg = merged.size() + " live leads · " + sourcesSnapshot.size() + " sources";
                        if (errs > 0) msg += " (" + errs + " offline)";
                        status.setText(msg);
                        updateNewBadge();
                        rebuildCategoryChips();
                        rescoreAndRender();
                        if ("saved".equals(activeTab)) renderSavedTab();
                        else if ("insights".equals(activeTab)) renderInsightsTab();
                        else if ("sources".equals(activeTab)) renderSourcesTab();
                        saveCachedLeadsAsync(new ArrayList<>(allLeads));
                        syncWithWebAsync();                    }
                });
            }
        });
    }

    private void updateNewBadge() {
        if (newBadge == null) return;
        if (newCount > 0) {
            newBadge.setText(newCount + " new");
            newBadge.setVisibility(View.VISIBLE);
            RadarSpring.pop(newBadge, 0.72f);
        } else {
            newBadge.setVisibility(View.GONE);
        }
    }

    // --------------------------------------------------------- sources ----

    private List<Source> buildSources() { return buildSources(false); }

    private List<Source> buildSources(boolean includeDisabled) {
        List<Source> s = new ArrayList<>();
        s.add(new Source("desktop_mega", "Cloud Mega-Index (24/7 CDN · 300+ Boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchDesktopMegaIndex(out); }
        });
        s.add(new Source("bigtech", "Big Tech: Amazon (1.7k+), Netflix, Nvidia (Deep Paginated)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchBigTechPack(out); }
        });
        s.add(new Source("oracle_hcm", "Enterprise HCM: Oracle (1.2k+) & JPMorgan Chase (1.4k+)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchOracleHcmPack(out); }
        });
        s.add(new Source("smartrecruiters", "SmartRecruiters: Bosch, ServiceNow, Experian, Western Digital", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchSmartRecruitersPack(out); }
        });
        s.add(new Source("workday_f500", "Fortune 500 Tech & Retail (16 Workday Boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchWorkdayF500Pack(out); }
        });
        s.add(new Source("workday_defense_hw", "Fortune 500 Aerospace, Defense & Silicon (13 Workday Boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchWorkdayDefenseHwPack(out); }
        });
        s.add(new Source("workday_finance", "Wall Street & FinServ (15 Workday Boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchWorkdayFinancePack(out); }
        });
        s.add(new Source("workday_enterprise", "Fortune 500 Health, Telecom & Consumer (13 Workday Boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchWorkdayEnterprisePack(out); }
        });
        s.add(new Source("aggregators", "Open Market: Arbeitnow, Himalayas, RemoteOK, Jobicy, Remotive", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchOpenMarketAggregators(out); }
        });
        s.add(new Source("remote_first", "Remote-First US Tech (22 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchRemoteFirstPack(out); }
        });
        s.add(new Source("greenhouse", "US Tech I: AI & Big Tech (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack(out); }
        });
        s.add(new Source("greenhouse2", "US Tech II: Cloud & Data (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack2(out); }
        });
        s.add(new Source("greenhouse3", "US Tech III: Enterprise & Auto (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack3(out); }
        });
        s.add(new Source("greenhouse4", "US Tech IV: Growth & DevTools (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack4(out); }
        });
        s.add(new Source("greenhouse5", "US Tech V: SpaceX, Anduril, Waymo, Datadog, MongoDB (14 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack5(out); }
        });
        s.add(new Source("greenhouse6", "US Tech VI: Fintech, SaaS, Gaming & Consumer (24 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchGreenhousePack6(out); }
        });
        s.add(new Source("ashby", "Ashby I: AI Labs & Startups (18 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchAshbyPack(out); }
        });
        s.add(new Source("ashby2", "Ashby II: High-Growth Tech (18 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchAshbyPack2(out); }
        });
        s.add(new Source("ashby3", "Ashby III: AI Labs & DevTools Mega Pack (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchAshbyPack3(out); }
        });
        s.add(new Source("lever", "Lever US Tech (20 boards)", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchLeverPack(out); }
        });
        s.add(new Source("hn", "HN: Who's Hiring", "gig") {
            void fetch(List<Lead> out) throws Exception { fetchHackerNews(out); }
        });
        s.add(new Source("bounties", "Bugcrowd + HackerOne + Algora Bounties", "bounty") {
            void fetch(List<Lead> out) throws Exception { fetchBugBounties(out); }
        });
        s.add(new Source("github", "GitHub bounties", "oss") {
            void fetch(List<Lead> out) throws Exception { fetchGitHubBounties(out); }
        });
        if (includeDisabled) return s;
        List<Source> enabled = new ArrayList<>();
        for (Source x : s) if (!disabledSources.contains(x.id)) enabled.add(x);
        return enabled;
    }

    /** Ultra-fast pull from 24/7 Cloud Mega-Index CDN (works anywhere on 5G/Wi-Fi without laptop!) with LAN fallback. */
    private void fetchDesktopMegaIndex(List<Lead> out) {
        String savedBase = prefs.getString("web_sync_url", "http://127.0.0.1:4321").trim();
        if (empty(savedBase)) savedBase = "http://127.0.0.1:4321";
        if (savedBase.endsWith("/")) savedBase = savedBase.substring(0, savedBase.length() - 1);
        long bust = System.currentTimeMillis() / 60000L;
        String[] candidates = {
            "http://127.0.0.1:4321/api/mega-jobs",
            savedBase + "/api/mega-jobs",
            "https://cybrdelic.github.io/opportunity-radar-index/mega-index.json.gz?t=" + bust,
            "https://raw.githubusercontent.com/cybrdelic/opportunity-radar-index/main/docs/mega-index.json.gz?t=" + bust
        };
        for (String targetUrl : candidates) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(targetUrl).openConnection();
                boolean isLocal = targetUrl.startsWith("http://127.") || targetUrl.startsWith("http://192.") || targetUrl.startsWith("http://100.");
                c.setConnectTimeout(isLocal ? 1400 : 4000);
                c.setReadTimeout(isLocal ? 20000 : 14000);
                c.setRequestProperty("Accept-Encoding", "gzip");
                c.setRequestProperty("User-Agent", "OpportunityRadar/51.0");
                if (c.getResponseCode() != 200) continue;
                InputStream raw = c.getInputStream();
                if (targetUrl.contains(".gz") || "gzip".equalsIgnoreCase(c.getContentEncoding())) {
                    raw = new java.util.zip.GZIPInputStream(raw);
                }
                int before = out.size();
                try (android.util.JsonReader jr = new android.util.JsonReader(
                        new BufferedReader(new InputStreamReader(raw, StandardCharsets.UTF_8), 65536))) {
                    jr.beginArray();
                    while (jr.hasNext()) {
                        Lead l = new Lead();
                        l.type = "gig";
                        jr.beginObject();
                        while (jr.hasNext()) {
                            String k = jr.nextName();
                            if (jr.peek() == android.util.JsonToken.NULL) { jr.skipValue(); continue; }
                            switch (k) {
                                case "source": l.source = jr.nextString(); break;
                                case "company": l.company = jr.nextString(); break;
                                case "title": l.title = jr.nextString(); break;
                                case "url": l.url = jr.nextString(); break;
                                case "meta": l.meta = jr.nextString(); break;
                                case "payText": l.payText = jr.nextString(); break;
                                case "payAmount": l.payAmount = jr.nextInt(); break;
                                case "payMin": l.payMin = jr.nextInt(); break;
                                case "payMax": l.payMax = jr.nextInt(); break;
                                case "annualBonus": l.annualBonus = jr.nextString(); break;
                                case "equityInfo": l.equityInfo = jr.nextString(); break;
                                case "isRemote": l.isRemote = jr.nextBoolean(); break;
                                case "minYoe": l.minYoe = jr.nextInt(); break;
                                case "maxYoe": l.maxYoe = jr.nextInt(); break;
                                case "techStack": l.techStack = jr.nextString(); break;
                                case "realTalk": l.realTalk = jr.nextString(); break;
                                case "description": l.description = jr.nextString(); break;
                                case "postedAt": l.postedAt = jr.nextLong(); break;
                                default: jr.skipValue(); break;
                            }
                        }
                        jr.endObject();
                        if (empty(l.title) || empty(l.url)) continue;
                        if (TitleFilter.isIrrelevantGigTitle(l.title)) continue;
                        l.date = l.postedAt > 0 ? isoFrom(l.postedAt) : "";
                        if (empty(l.payText) && !empty(l.description)) {
                            l.payText = extractPayText(l.description);
                            l.payAmount = parsePayAmount(l.payText);
                        }
                        finalize(l);
                        if (!l.nonUsdCurrency) out.add(l);
                    }
                    jr.endArray();
                }
                if (out.size() > before) return;
            } catch (Throwable ignored) {
            } finally {
                if (c != null) try { c.disconnect(); } catch (Throwable ignored) {}
            }
        }
    }

    /** Big Tech official public APIs: Amazon, Microsoft, Netflix, Nvidia (Workday CXS). */
    private void fetchBigTechPack(List<Lead> out) throws Exception {
        // 1. Amazon Jobs JSON (software-development + machine-learning-science US roles)
        String[] amzCats = {"software-development", "machine-learning-science"};
        for (int ci = 0; ci < amzCats.length; ci++) {
            int maxOff = (ci == 0) ? 800 : 300;
            for (int amzOff = 0; amzOff < maxOff; amzOff += 100) {
                try {
                    JSONObject json = new JSONObject(httpGet(
                        "https://www.amazon.jobs/en/search.json?normalized_country_code[]=USA&category[]=" + amzCats[ci] + "&offset=" + amzOff + "&result_limit=100", 3 * 1024 * 1024));
                    JSONArray jobs = json.optJSONArray("jobs");
                    if (jobs == null || jobs.length() == 0) break;
                    for (int i = 0; i < jobs.length(); i++) {
                        JSONObject j = jobs.optJSONObject(i);
                        if (j == null) continue;
                        String title = clean(j.optString("title"));
                        if (empty(title)) continue;
                        Lead l = new Lead();
                        l.type = "gig"; l.source = "Amazon"; l.company = "Amazon";
                        l.title = title;
                        String jp = j.optString("job_path");
                        l.url = empty(jp) ? "" : ("https://www.amazon.jobs" + jp);
                        l.meta = clean(j.optString("normalized_location", "USA"));
                        l.description = clean(j.optString("description") + "\n\n" + j.optString("basic_qualifications") + "\n\n" + j.optString("preferred_qualifications"));
                        l.payText = extractPayText(l.description);
                        l.payAmount = parsePayAmount(l.payText);
                        l.date = j.optString("posted_date");
                        l.postedAt = parseTime(l.date);
                        finalize(l);
                        if (!l.nonUsdCurrency && !empty(l.url)) out.add(l);
                    }
                    if (jobs.length() < 100) break;
                } catch (Exception ignored) { break; }
            }
        }

        // 2. Microsoft Careers JSON
        try {
            JSONObject json = new JSONObject(httpGet(
                "https://gcsservices.careers.microsoft.com/search/api/v1/search?l=en_us&pg=1&pgSz=40&o=Relevance&flt=true&q=software%20engineer&lc=United%20States", 2 * 1024 * 1024));
            JSONObject op = json.optJSONObject("operationResult");
            JSONObject res = op != null ? op.optJSONObject("result") : null;
            JSONArray jobs = res != null ? res.optJSONArray("jobs") : null;
            if (jobs != null) {
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("title"));
                    String jid = j.optString("jobId");
                    if (empty(title) || empty(jid)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Microsoft"; l.company = "Microsoft";
                    l.title = title;
                    l.url = "https://jobs.careers.microsoft.com/global/en/job/" + jid;
                    JSONObject props = j.optJSONObject("properties");
                    l.meta = "United States";
                    l.description = props != null ? htmlToPlainText(props.optString("description")) : "";
                    l.payText = extractPayText(l.description);
                    l.payAmount = parsePayAmount(l.payText);
                    l.date = j.optString("postingDate");
                    l.postedAt = parseTime(l.date);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
            }
        } catch (Exception ignored) {}

        // 3. Netflix Eightfold API (paginated newest US SWE roles: 3 pages x 40 = up to 120)
        for (int nfStart = 0; nfStart < 400; nfStart += 40) try {
            JSONObject json = new JSONObject(httpGet(
                "https://explore.jobs.netflix.net/api/apply/v2/jobs?domain=netflix.com&query=software+engineer&location=United+States&start=" + nfStart + "&num=40&sort_by=new", 2 * 1024 * 1024));
            JSONArray jobs = json.optJSONArray("positions");
            if (jobs != null) {
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Netflix"; l.company = "Netflix";
                    l.title = clean(j.optString("name"));
                    l.url = j.optString("canonicalPositionUrl");
                    l.meta = clean(j.optString("location", "United States"));
                    l.description = htmlToPlainText(j.optString("job_description"));
                    l.payText = extractPayText(l.description);
                    l.payAmount = parsePayAmount(l.payText);
                    l.postedAt = j.optLong("t_create", 0) * 1000L;
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency && !empty(l.url)) out.add(l);
                }
            }
        } catch (Exception ignored) {}

        // 4. Nvidia Workday CXS POST API (paginated up to 160 roles + real postedOn parser)
        for (int nvOff = 0; nvOff < 160; nvOff += 20) try {
            HttpURLConnection c = (HttpURLConnection) new java.net.URL(
                "https://nvidia.wd5.myworkdayjobs.com/wday/cxs/nvidia/NVIDIAExternalCareerSite/jobs").openConnection();
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setConnectTimeout(6000);
            c.setReadTimeout(6000);
            c.setRequestProperty("Content-Type", "application/json");
            c.setRequestProperty("User-Agent", "OpportunityRadar/50.0");
            byte[] reqBytes = ("{\"appliedFacets\":{},\"limit\":20,\"offset\":" + nvOff + ",\"searchText\":\"Software Engineer\"}").getBytes(StandardCharsets.UTF_8);
            try (java.io.OutputStream os = c.getOutputStream()) { os.write(reqBytes); }
            if (c.getResponseCode() != 200) break;
            try (InputStream is = c.getInputStream()) {
                java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                byte[] buf = new byte[4096]; int n;
                while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
                JSONArray jobs = new JSONObject(baos.toString("UTF-8")).optJSONArray("jobPostings");
                if (jobs == null || jobs.length() == 0) break;
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String ep = j.optString("externalPath");
                    if (empty(ep)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Nvidia"; l.company = "Nvidia";
                    l.title = clean(j.optString("title"));
                    l.url = "https://nvidia.wd5.myworkdayjobs.com/en-US/NVIDIAExternalCareerSite" + ep;
                    l.meta = clean(j.optString("locationsText", "United States"));
                    l.description = "Nvidia — " + l.title + " (" + l.meta + ").";
                    l.postedAt = parseWorkdayPostedOn(j.optString("postedOn", ""));
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
                if (jobs.length() < 20) break;
            }
        } catch (Exception ignored) { break; }
    }

    /** Public Greenhouse JSON boards (Pack 1): AI & Tier-1 Tech (20 boards). */
    /** Verified Fortune 500 Workday CXS Public APIs (Salesforce, Adobe, Capital One, PayPal, Intel, Workday, Target). */
    private long parseWorkdayPostedOn(String s) {
        long now = System.currentTimeMillis();
        if (empty(s)) return 0L;
        String low = s.toLowerCase(Locale.US);
        // "Posted 30+ Days Ago" is an open-ended bucket — return 0 (undated) so thousands don't pile onto one fake date!
        if (low.contains("30+") || low.contains("+")) return 0L;
        if (low.contains("today")) return now;
        if (low.contains("yesterday")) return now - 86400000L;
        Matcher m = Pattern.compile("(\\d+)").matcher(low);
        if (m.find()) {
            try {
                int d = Integer.parseInt(m.group(1));
                if (d >= 1 && d <= 29) return now - (d * 86400000L);
            } catch (Exception ignored) {}
        }
        return 0L;
    }

    private void fetchWorkdayBoards(String[][] wdBoards, final List<Lead> out, final int maxPerCompany) {
        ExecutorService sub = Executors.newFixedThreadPool(Math.min(12, wdBoards.length));
        final List<Lead> syncOut = Collections.synchronizedList(new ArrayList<Lead>());
        final CountDownLatch latch = new CountDownLatch(wdBoards.length);
        for (final String[] b : wdBoards) {
            sub.submit(new Runnable() {
                public void run() {
                    try {
                        for (int off = 0; off < maxPerCompany; off += 20) {
                            try {
                                HttpURLConnection c = (HttpURLConnection) new java.net.URL(b[1]).openConnection();
                                c.setRequestMethod("POST");
                                c.setDoOutput(true);
                                c.setConnectTimeout(4500);
                                c.setReadTimeout(4500);
                                c.setRequestProperty("Content-Type", "application/json");
                                c.setRequestProperty("User-Agent", "OpportunityRadar/24.0");
                                byte[] req = new JSONObject().put("appliedFacets", new JSONObject()).put("limit", 20).put("offset", off).put("searchText", "Software Engineer").toString().getBytes(StandardCharsets.UTF_8);
                                try (java.io.OutputStream os = c.getOutputStream()) { os.write(req); }
                                if (c.getResponseCode() != 200) break;
                                String body;
                                try (InputStream is = c.getInputStream(); java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream()) {
                                    byte[] buf = new byte[8192]; int r;
                                    while ((r = is.read(buf)) != -1) bos.write(buf, 0, r);
                                    body = bos.toString("UTF-8");
                                }
                                JSONArray arr = new JSONObject(body).optJSONArray("jobPostings");
                                if (arr == null || arr.length() == 0) break;
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject j = arr.optJSONObject(i);
                                    if (j == null) continue;
                                    String title = clean(j.optString("title"));
                                    String ext = j.optString("externalPath", "");
                                    if (empty(title) || empty(ext)) continue;
                                    Lead l = new Lead();
                                    l.type = "gig"; l.source = b[0]; l.company = b[0];
                                    l.title = title;
                                    l.url = b[2] + ext;
                                    l.meta = clean(j.optString("locationsText", "United States"));
                                    l.description = b[0] + " — " + title + " (" + l.meta + ").";
                                    l.postedAt = parseWorkdayPostedOn(j.optString("postedOn", ""));
                                    l.date = isoFrom(l.postedAt);
                                    MainActivity.this.finalize(l);
                                    if (!l.nonUsdCurrency) syncOut.add(l);
                                }
                                if (arr.length() < 20) break;
                            } catch (Exception ignored) { break; }
                        }
                    } finally { latch.countDown(); }
                }
            });
        }
        try { latch.await(12, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        sub.shutdownNow();
        out.addAll(syncOut);
    }

    /** Fortune 500 Tech & Retail Workday CXS (16 verified live boards, paginated up to 400/company). */
    private void fetchWorkdayF500Pack(List<Lead> out) {
        String[][] wdBoards = {
            {"Salesforce", "https://salesforce.wd12.myworkdayjobs.com/wday/cxs/salesforce/External_Career_Site/jobs", "https://salesforce.wd12.myworkdayjobs.com/External_Career_Site"},
            {"Adobe", "https://adobe.wd5.myworkdayjobs.com/wday/cxs/adobe/external_experienced/jobs", "https://adobe.wd5.myworkdayjobs.com/external_experienced"},
            {"Capital One", "https://capitalone.wd12.myworkdayjobs.com/wday/cxs/capitalone/Capital_One/jobs", "https://capitalone.wd12.myworkdayjobs.com/Capital_One"},
            {"PayPal", "https://paypal.wd12.myworkdayjobs.com/wday/cxs/paypal/jobs/jobs", "https://paypal.wd12.myworkdayjobs.com/jobs"},
            {"Intel", "https://intel.wd1.myworkdayjobs.com/wday/cxs/intel/External/jobs", "https://intel.wd1.myworkdayjobs.com/External"},
            {"Workday", "https://workday.wd5.myworkdayjobs.com/wday/cxs/workday/Workday/jobs", "https://workday.wd5.myworkdayjobs.com/Workday"},
            {"Target", "https://target.wd5.myworkdayjobs.com/wday/cxs/target/targetcareers/jobs", "https://target.wd5.myworkdayjobs.com/targetcareers"},
            {"Nvidia", "https://nvidia.wd5.myworkdayjobs.com/wday/cxs/nvidia/NVIDIAExternalCareerSite/jobs", "https://nvidia.wd5.myworkdayjobs.com/NVIDIAExternalCareerSite"},
            {"Cisco", "https://cisco.wd5.myworkdayjobs.com/wday/cxs/cisco/Cisco_Careers/jobs", "https://cisco.wd5.myworkdayjobs.com/Cisco_Careers"},
            {"HPE", "https://hpe.wd5.myworkdayjobs.com/wday/cxs/hpe/Jobsathpe/jobs", "https://hpe.wd5.myworkdayjobs.com/Jobsathpe"},
            {"HP Inc", "https://hp.wd5.myworkdayjobs.com/wday/cxs/hp/ExternalCareerSite/jobs", "https://hp.wd5.myworkdayjobs.com/ExternalCareerSite"},
            {"Broadcom", "https://broadcom.wd1.myworkdayjobs.com/wday/cxs/broadcom/External_Career/jobs", "https://broadcom.wd1.myworkdayjobs.com/External_Career"},
            {"CrowdStrike", "https://crowdstrike.wd5.myworkdayjobs.com/wday/cxs/crowdstrike/crowdstrikecareers/jobs", "https://crowdstrike.wd5.myworkdayjobs.com/crowdstrikecareers"},
            {"Red Hat", "https://redhat.wd5.myworkdayjobs.com/wday/cxs/redhat/jobs/jobs", "https://redhat.wd5.myworkdayjobs.com/jobs"},
            {"eBay", "https://ebay.wd5.myworkdayjobs.com/wday/cxs/ebay/apply/jobs", "https://ebay.wd5.myworkdayjobs.com/apply"},
            {"Home Depot", "https://homedepot.wd5.myworkdayjobs.com/wday/cxs/homedepot/CareerDepot/jobs", "https://homedepot.wd5.myworkdayjobs.com/CareerDepot"}
        };
        fetchWorkdayBoards(wdBoards, out, 140);
    }

    /** Fortune 500 Aerospace, Defense & Silicon Workday CXS (13 verified live boards, up to 400/company). */
    private void fetchWorkdayDefenseHwPack(List<Lead> out) {
        String[][] wdBoards = {
            {"Northrop Grumman", "https://ngc.wd1.myworkdayjobs.com/wday/cxs/ngc/Northrop_Grumman_External_Site/jobs", "https://ngc.wd1.myworkdayjobs.com/Northrop_Grumman_External_Site"},
            {"Raytheon RTX", "https://globalhr.wd5.myworkdayjobs.com/wday/cxs/globalhr/REC_RTX_Ext_Gateway/jobs", "https://globalhr.wd5.myworkdayjobs.com/REC_RTX_Ext_Gateway"},
            {"Leidos", "https://leidos.wd5.myworkdayjobs.com/wday/cxs/leidos/External/jobs", "https://leidos.wd5.myworkdayjobs.com/External"},
            {"Booz Allen", "https://bah.wd1.myworkdayjobs.com/wday/cxs/bah/BAH_Jobs/jobs", "https://bah.wd1.myworkdayjobs.com/BAH_Jobs"},
            {"Analog Devices", "https://analogdevices.wd1.myworkdayjobs.com/wday/cxs/analogdevices/External/jobs", "https://analogdevices.wd1.myworkdayjobs.com/External"},
            {"Applied Materials", "https://amat.wd1.myworkdayjobs.com/wday/cxs/amat/External/jobs", "https://amat.wd1.myworkdayjobs.com/External"},
            {"Micron", "https://micron.wd1.myworkdayjobs.com/wday/cxs/micron/External/jobs", "https://micron.wd1.myworkdayjobs.com/External"},
            {"Motorola Solutions", "https://motorolasolutions.wd5.myworkdayjobs.com/wday/cxs/motorolasolutions/Careers/jobs", "https://motorolasolutions.wd5.myworkdayjobs.com/Careers"},
            {"Marvell", "https://marvell.wd1.myworkdayjobs.com/wday/cxs/marvell/MarvellCareers/jobs", "https://marvell.wd1.myworkdayjobs.com/MarvellCareers"},
            {"Cadence", "https://cadence.wd1.myworkdayjobs.com/wday/cxs/cadence/External_Careers/jobs", "https://cadence.wd1.myworkdayjobs.com/External_Careers"},
            {"General Motors", "https://generalmotors.wd5.myworkdayjobs.com/wday/cxs/generalmotors/Careers_GM/jobs", "https://generalmotors.wd5.myworkdayjobs.com/Careers_GM"},
            {"Boeing", "https://boeing.wd1.myworkdayjobs.com/wday/cxs/boeing/EXTERNAL_CAREERS/jobs", "https://boeing.wd1.myworkdayjobs.com/EXTERNAL_CAREERS"},
            {"Caterpillar", "https://cat.wd5.myworkdayjobs.com/wday/cxs/cat/CaterpillarCareers/jobs", "https://cat.wd5.myworkdayjobs.com/CaterpillarCareers"}
        };
        fetchWorkdayBoards(wdBoards, out, 140);
    }

    /** Wall Street & FinServ Workday CXS (15 verified live boards, up to 300/company). */
    private void fetchWorkdayFinancePack(List<Lead> out) {
        String[][] wdBoards = {
            {"Citi", "https://citi.wd5.myworkdayjobs.com/wday/cxs/citi/2/jobs", "https://citi.wd5.myworkdayjobs.com/2"},
            {"State Street", "https://statestreet.wd1.myworkdayjobs.com/wday/cxs/statestreet/Global/jobs", "https://statestreet.wd1.myworkdayjobs.com/Global"},
            {"Mastercard", "https://mastercard.wd1.myworkdayjobs.com/wday/cxs/mastercard/CorporateCareers/jobs", "https://mastercard.wd1.myworkdayjobs.com/CorporateCareers"},
            {"Fidelity", "https://fmr.wd1.myworkdayjobs.com/wday/cxs/fmr/FidelityCareers/jobs", "https://fmr.wd1.myworkdayjobs.com/FidelityCareers"},
            {"Morgan Stanley", "https://ms.wd5.myworkdayjobs.com/wday/cxs/ms/External/jobs", "https://ms.wd5.myworkdayjobs.com/External"},
            {"FIS", "https://fis.wd5.myworkdayjobs.com/wday/cxs/fis/SearchJobs/jobs", "https://fis.wd5.myworkdayjobs.com/SearchJobs"},
            {"Bank of America", "https://ghr.wd1.myworkdayjobs.com/wday/cxs/ghr/Lateral-US/jobs", "https://ghr.wd1.myworkdayjobs.com/Lateral-US"},
            {"Fiserv", "https://fiserv.wd5.myworkdayjobs.com/wday/cxs/fiserv/EXT/jobs", "https://fiserv.wd5.myworkdayjobs.com/EXT"},
            {"BlackRock", "https://blackrock.wd1.myworkdayjobs.com/wday/cxs/blackrock/BlackRock_Professional/jobs", "https://blackrock.wd1.myworkdayjobs.com/BlackRock_Professional"},
            {"Truist", "https://truist.wd1.myworkdayjobs.com/wday/cxs/truist/Careers/jobs", "https://truist.wd1.myworkdayjobs.com/Careers"},
            {"Equifax", "https://equifax.wd5.myworkdayjobs.com/wday/cxs/equifax/External/jobs", "https://equifax.wd5.myworkdayjobs.com/External"},
            {"Travelers", "https://travelers.wd5.myworkdayjobs.com/wday/cxs/travelers/External/jobs", "https://travelers.wd5.myworkdayjobs.com/External"},
            {"US Bank", "https://usbank.wd1.myworkdayjobs.com/wday/cxs/usbank/US_Bank_Careers/jobs", "https://usbank.wd1.myworkdayjobs.com/US_Bank_Careers"},
            {"TransUnion", "https://transunion.wd5.myworkdayjobs.com/wday/cxs/transunion/TransUnion/jobs", "https://transunion.wd5.myworkdayjobs.com/TransUnion"},
            {"PNC", "https://pnc.wd5.myworkdayjobs.com/wday/cxs/pnc/External/jobs", "https://pnc.wd5.myworkdayjobs.com/External"}
        };
        fetchWorkdayBoards(wdBoards, out, 140);
    }

    /** Fortune 500 Health, Telecom & Consumer Workday CXS (13 verified live boards). */
    private void fetchWorkdayEnterprisePack(List<Lead> out) {
        String[][] wdBoards = {
            {"Johnson & Johnson", "https://jj.wd5.myworkdayjobs.com/wday/cxs/jj/JJ/jobs", "https://jj.wd5.myworkdayjobs.com/JJ"},
            {"T-Mobile", "https://tmobile.wd1.myworkdayjobs.com/wday/cxs/tmobile/External/jobs", "https://tmobile.wd1.myworkdayjobs.com/External"},
            {"CVS Health", "https://cvshealth.wd1.myworkdayjobs.com/wday/cxs/cvshealth/CVS_Health_Careers/jobs", "https://cvshealth.wd1.myworkdayjobs.com/CVS_Health_Careers"},
            {"Merck", "https://msd.wd5.myworkdayjobs.com/wday/cxs/msd/SearchJobs/jobs", "https://msd.wd5.myworkdayjobs.com/SearchJobs"},
            {"Cigna", "https://cigna.wd5.myworkdayjobs.com/wday/cxs/cigna/cignacareers/jobs", "https://cigna.wd5.myworkdayjobs.com/cignacareers"},
            {"Nike", "https://nike.wd1.myworkdayjobs.com/wday/cxs/nike/nke/jobs", "https://nike.wd1.myworkdayjobs.com/nke"},
            {"3M", "https://3m.wd1.myworkdayjobs.com/wday/cxs/3m/Search/jobs", "https://3m.wd1.myworkdayjobs.com/Search"},
            {"AT&T", "https://att.wd1.myworkdayjobs.com/wday/cxs/att/ATTGeneral/jobs", "https://att.wd1.myworkdayjobs.com/ATTGeneral"},
            {"Humana", "https://humana.wd5.myworkdayjobs.com/wday/cxs/humana/Humana_External_Career_Site/jobs", "https://humana.wd5.myworkdayjobs.com/Humana_External_Career_Site"},
            {"Verizon", "https://verizon.wd12.myworkdayjobs.com/wday/cxs/verizon/verizon-careers/jobs", "https://verizon.wd12.myworkdayjobs.com/verizon-careers"},
            {"Warner Bros", "https://warnerbros.wd5.myworkdayjobs.com/wday/cxs/warnerbros/global/jobs", "https://warnerbros.wd5.myworkdayjobs.com/global"},
            {"Zoom", "https://zoom.wd5.myworkdayjobs.com/wday/cxs/zoom/Zoom/jobs", "https://zoom.wd5.myworkdayjobs.com/Zoom"},
            {"Disney", "https://disney.wd5.myworkdayjobs.com/wday/cxs/disney/disneycareer/jobs", "https://disney.wd5.myworkdayjobs.com/disneycareer"}
        };
        fetchWorkdayBoards(wdBoards, out, 120);
    }

    /** Oracle Cloud HCM Public REST API: Oracle (1,260+ SWE) & JPMorgan Chase (1,430+ SWE). */
    private void fetchOracleHcmPack(List<Lead> out) {
        String[][] tenants = {
            {"Oracle", "https://eeho.fa.us2.oraclecloud.com/hcmRestApi/resources/latest/recruitingCEJobRequisitions?onlyData=true&expand=requisitionList.secondaryLocations&finder=findReqs;siteNumber=CX_45001,limit=50,keyword=%22Software%20Engineer%22,offset=", "https://eeho.fa.us2.oraclecloud.com/hcmUI/CandidateExperience/en/sites/CX_45001/job/"},
            {"JPMorgan Chase", "https://jpmc.fa.oraclecloud.com/hcmRestApi/resources/latest/recruitingCEJobRequisitions?onlyData=true&expand=requisitionList.secondaryLocations&finder=findReqs;siteNumber=CX_1001,limit=50,keyword=%22Software%20Engineer%22,offset=", "https://jpmc.fa.oraclecloud.com/hcmUI/CandidateExperience/en/sites/CX_1001/job/"}
        };
        for (String[] t : tenants) {
            for (int off = 0; off < 400; off += 50) {
                try {
                    JSONObject json = new JSONObject(httpGet(t[1] + off, 3 * 1024 * 1024));
                    JSONArray items = json.optJSONArray("items");
                    if (items == null || items.length() == 0) break;
                    JSONArray reqs = items.getJSONObject(0).optJSONArray("requisitionList");
                    if (reqs == null || reqs.length() == 0) break;
                    for (int i = 0; i < reqs.length(); i++) {
                        JSONObject j = reqs.optJSONObject(i);
                        if (j == null) continue;
                        String title = clean(j.optString("Title"));
                        String id = j.optString("Id");
                        if (empty(title) || empty(id)) continue;
                        Lead l = new Lead();
                        l.type = "gig"; l.source = t[0]; l.company = t[0];
                        l.title = title;
                        l.url = t[2] + id;
                        l.meta = clean(j.optString("PrimaryLocation", "United States"));
                        String desc = clean(j.optString("ShortDescriptionStr", ""));
                        l.description = empty(desc) ? (t[0] + " — " + title + " (" + l.meta + ").") : desc;
                        l.payText = extractPayText(l.description);
                        l.payAmount = parsePayAmount(l.payText);
                        l.date = j.optString("PostedDate", "");
                        l.postedAt = parseTime(l.date);
                        finalize(l);
                        if (!l.nonUsdCurrency) out.add(l);
                    }
                    if (reqs.length() < 50) break;
                } catch (Exception ignored) { break; }
            }
        }
    }

    /** SmartRecruiters Public JSON API: Bosch, ServiceNow, Experian, Devoteam, Western Digital, Avery Dennison, Ubisoft. */
    private void fetchSmartRecruitersPack(List<Lead> out) {
        String[][] boards = {
            {"BoschGroup", "Bosch"}, {"ServiceNow", "ServiceNow"}, {"Experian", "Experian"},
            {"Devoteam", "Devoteam"}, {"WesternDigital", "Western Digital"},
            {"AveryDennison", "Avery Dennison"}, {"Ubisoft2", "Ubisoft"}
        };
        for (String[] b : boards) {
            for (int off = 0; off < 300; off += 100) {
                try {
                    JSONObject json = new JSONObject(httpGet(
                        "https://api.smartrecruiters.com/v1/companies/" + b[0] + "/postings?q=software&limit=100&offset=" + off, 2 * 1024 * 1024));
                    JSONArray arr = json.optJSONArray("content");
                    if (arr == null || arr.length() == 0) break;
                    for (int i = 0; i < arr.length(); i++) {
                        JSONObject j = arr.optJSONObject(i);
                        if (j == null) continue;
                        String title = clean(j.optString("name"));
                        String id = j.optString("id");
                        if (empty(title) || empty(id)) continue;
                        JSONObject loc = j.optJSONObject("location");
                        String city = loc != null ? loc.optString("city", "") : "";
                        String region = loc != null ? loc.optString("region", "") : "";
                        String country = loc != null ? loc.optString("country", "") : "";
                        String locStr = clean((city + (empty(region) ? "" : ", " + region) + (empty(country) ? "" : " (" + country.toUpperCase(Locale.US) + ")")).trim());
                        Lead l = new Lead();
                        l.type = "gig"; l.source = b[1]; l.company = b[1];
                        l.title = title;
                        l.url = "https://jobs.smartrecruiters.com/" + b[0] + "/" + id;
                        l.meta = empty(locStr) ? "United States" : locStr;
                        if (loc != null && loc.optBoolean("remote", false)) l.isRemote = true;
                        l.description = b[1] + " — " + title + " (" + l.meta + ").";
                        l.date = j.optString("releasedDate", "");
                        l.postedAt = parseTime(l.date);
                        finalize(l);
                        if (!l.nonUsdCurrency) out.add(l);
                    }
                    if (arr.length() < 100) break;
                } catch (Exception ignored) { break; }
            }
        }
    }

    private boolean isTechTitle(String title) { return TitleFilter.isTechTitle(title); }

    /** Open Market Public Aggregators: Himalayas.app + Jobicy Engineering + Remotive Software Dev. */
    private void fetchOpenMarketAggregators(List<Lead> out) {
        // 1. Himalayas.app paginated remote/US tech jobs (5 pages x 20 = 100 fresh roles across all companies)
        for (int off = 0; off < 400; off += 20) {
            try {
                JSONObject json = new JSONObject(httpGet("https://himalayas.app/jobs/api?limit=20&offset=" + off, 2 * 1024 * 1024));
                JSONArray jobs = json.optJSONArray("jobs");
                if (jobs == null || jobs.length() == 0) break;
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("title"));
                    String url = j.optString("applicationLink", j.optString("guid", ""));
                    if (empty(title) || empty(url) || !isTechTitle(title)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Himalayas";
                    l.company = clean(j.optString("companyName", "Tech Co"));
                    l.title = title;
                    l.url = url;
                    l.isRemote = true;
                    l.meta = "Remote";
                    l.description = htmlToPlainText(j.optString("description", j.optString("excerpt", "")));
                    int minS = j.optInt("minSalary", 0), maxS = j.optInt("maxSalary", 0);
                    if (minS >= 50000 && maxS >= minS) {
                        l.payText = "$" + fmtK(minS) + " – $" + fmtK(maxS);
                        l.payAmount = (minS + maxS) / 2;
                    } else {
                        l.payText = extractPayText(l.description);
                        l.payAmount = parsePayAmount(l.payText);
                    }
                    long pub = j.optLong("pubDate", 0L);
                    l.postedAt = pub > 100000000000L ? pub : (pub > 0 ? pub * 1000L : System.currentTimeMillis());
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
            } catch (Exception ignored) { break; }
        }
        // 2. Jobicy Engineering API (up to 100 live engineering roles)
        try {
            JSONObject json = new JSONObject(httpGet("https://jobicy.com/api/v2/remote-jobs?count=100&industry=engineering", 2 * 1024 * 1024));
            JSONArray jobs = json.optJSONArray("jobs");
            if (jobs != null) {
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("jobTitle"));
                    String url = j.optString("url", "");
                    if (empty(title) || empty(url)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Jobicy";
                    l.company = clean(j.optString("companyName", "Tech Co"));
                    l.title = title;
                    l.url = url;
                    l.isRemote = true;
                    l.meta = clean(j.optString("jobGeo", "Remote")) + " | Remote";
                    l.description = htmlToPlainText(j.optString("jobDescription", j.optString("jobExcerpt", "")));
                    int minS = j.optInt("annualSalaryMin", 0), maxS = j.optInt("annualSalaryMax", 0);
                    if (minS >= 50000 && maxS >= minS) {
                        l.payText = "$" + fmtK(minS) + " – $" + fmtK(maxS);
                        l.payAmount = (minS + maxS) / 2;
                    } else {
                        l.payText = extractPayText(l.description);
                        l.payAmount = parsePayAmount(l.payText);
                    }
                    l.postedAt = parseTime(j.optString("pubDate", ""));
                    if (l.postedAt <= 0) l.postedAt = System.currentTimeMillis();
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
            }
        } catch (Exception ignored) {}
        // 3. Remotive Software Dev API
        try {
            JSONObject json = new JSONObject(httpGet("https://remotive.com/api/remote-jobs?category=software-dev&limit=100", 2 * 1024 * 1024));
            JSONArray jobs = json.optJSONArray("jobs");
            if (jobs != null) {
                for (int i = 0; i < jobs.length(); i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("title"));
                    String url = j.optString("url", "");
                    if (empty(title) || empty(url)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Remotive";
                    l.company = clean(j.optString("company_name", "Tech Co"));
                    l.title = title;
                    l.url = url;
                    l.isRemote = true;
                    l.meta = clean(j.optString("candidate_required_location", "Remote")) + " | Remote";
                    l.description = htmlToPlainText(j.optString("description", ""));
                    l.payText = clean(j.optString("salary", ""));
                    if (empty(l.payText)) l.payText = extractPayText(l.description);
                    l.payAmount = parsePayAmount(l.payText);
                    l.postedAt = parseTime(j.optString("publication_date", ""));
                    if (l.postedAt <= 0) l.postedAt = System.currentTimeMillis();
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
            }
        } catch (Exception ignored) {}
        // 4. RemoteOK Public JSON API (~100 live remote tech roles)
        try {
            JSONArray arr = new JSONArray(httpGet("https://remoteok.com/api", 2 * 1024 * 1024));
            for (int i = 1; i < arr.length(); i++) {
                JSONObject j = arr.optJSONObject(i);
                if (j == null) continue;
                String title = clean(j.optString("position"));
                String url = j.optString("url", "");
                if (empty(title) || empty(url)) continue;
                Lead l = new Lead();
                l.type = "gig"; l.source = "RemoteOK";
                l.company = clean(j.optString("company", "Remote Co"));
                l.title = title;
                l.url = url;
                l.isRemote = true;
                l.meta = clean(j.optString("location", "Remote")) + " | Remote";
                l.description = htmlToPlainText(j.optString("description", ""));
                int minS = j.optInt("salary_min", 0), maxS = j.optInt("salary_max", 0);
                if (minS >= 50000 && maxS >= minS) {
                    l.payText = "$" + fmtK(minS) + " – $" + fmtK(maxS);
                    l.payAmount = (minS + maxS) / 2;
                } else {
                    l.payText = extractPayText(l.description);
                    l.payAmount = parsePayAmount(l.payText);
                }
                long ep = j.optLong("epoch", 0L);
                l.postedAt = ep > 0 ? ep * 1000L : parseTime(j.optString("date", ""));
                l.date = isoFrom(l.postedAt);
                finalize(l);
                if (!l.nonUsdCurrency) out.add(l);
            }
        } catch (Exception ignored) {}
        // 5. Arbeitnow Public Job Board API (5 pages x 300 = up to 1,500 live roles)
        for (int pg = 1; pg <= 2; pg++) {
            try {
                JSONObject json = new JSONObject(httpGet("https://www.arbeitnow.com/api/job-board-api?page=" + pg, 3 * 1024 * 1024));
                JSONArray arr = json.optJSONArray("data");
                if (arr == null || arr.length() == 0) break;
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject j = arr.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("title"));
                    String url = j.optString("url", "");
                    if (empty(title) || empty(url) || !isTechTitle(title)) continue;
                    Lead l = new Lead();
                    l.type = "gig"; l.source = "Arbeitnow";
                    l.company = clean(j.optString("company_name", "Tech Co"));
                    l.title = title;
                    l.url = url;
                    l.isRemote = j.optBoolean("remote", false);
                    l.meta = clean(j.optString("location", l.isRemote ? "Remote" : ""));
                    l.description = htmlToPlainText(j.optString("description", ""));
                    l.payText = extractPayText(l.description);
                    l.payAmount = parsePayAmount(l.payText);
                    long cr = j.optLong("created_at", 0L);
                    l.postedAt = cr > 0 ? cr * 1000L : System.currentTimeMillis();
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) out.add(l);
                }
            } catch (Exception ignored) { break; }
        }
    }

    private void fetchRemoteFirstPack(List<Lead> out) throws Exception {
        String[][] gh = {
            {"gitlab", "GitLab"}, {"grafanalabs", "Grafana Labs"}, {"snyk", "Snyk"},
            {"launchdarkly", "LaunchDarkly"}, {"elastic", "Elastic"}, {"confluent", "Confluent"},
            {"hashicorp", "HashiCorp"}, {"twilio", "Twilio"}, {"dropbox", "Dropbox"},
            {"airbnb", "Airbnb"}, {"coinbase", "Coinbase"}, {"duolingo", "Duolingo"},
            {"airtable", "Airtable"}, {"retool", "Retool"}, {"postman", "Postman"},
            {"sourcegraph", "Sourcegraph"}, {"cockroachlabs", "CockroachDB"}, {"planetscale", "PlanetScale"},
            {"chainguard", "Chainguard"}, {"tailscale", "Tailscale"}, {"mux", "Mux"}, {"gusto", "Gusto"}
        };
        fetchGreenhouseBoards(gh, out, 3000);
    }

    private void fetchGreenhousePack(List<Lead> out) throws Exception {
        String[][] boards = {
            {"stripe", "Stripe"}, {"anthropic", "Anthropic"}, {"figma", "Figma"},
            {"discord", "Discord"}, {"cloudflare", "Cloudflare"}, {"databricks", "Databricks"},
            {"coinbase", "Coinbase"}, {"scaleai", "Scale AI"}, {"airbnb", "Airbnb"},
            {"brex", "Brex"}, {"doordashusa", "DoorDash"}, {"robinhood", "Robinhood"},
            {"xai", "xAI"}, {"algolia", "Algolia"}, {"descript", "Descript"},
            {"vercel", "Vercel"}, {"instacart", "Instacart"}, {"lyft", "Lyft"},
            {"pinterest", "Pinterest"}, {"reddit", "Reddit"}, {"roblox", "Roblox"},
            {"airtable", "Airtable"}, {"dropbox", "Dropbox"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    /** Public Greenhouse JSON boards (Pack 2): Cloud, Infra, Data & Fintech (20 boards). */
    private void fetchGreenhousePack2(List<Lead> out) throws Exception {
        String[][] boards = {
            {"gitlab", "GitLab"}, {"gusto", "Gusto"}, {"chime", "Chime"},
            {"samsara", "Samsara"}, {"datadog", "Datadog"}, {"okta", "Okta"},
            {"mongodb", "MongoDB"}, {"elastic", "Elastic"}, {"cockroachlabs", "Cockroach Labs"},
            {"confluent", "Confluent"}, {"hashicorp", "HashiCorp"}, {"twilio", "Twilio"},
            {"asana", "Asana"}, {"duolingo", "Duolingo"}, {"affirm", "Affirm"},
            {"sofi", "SoFi"}, {"block", "Block"}, {"squarespace", "Squarespace"},
            {"intercom", "Intercom"}, {"amplitude", "Amplitude"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    /** Public Greenhouse JSON boards (Pack 3): Security, Autonomy & Enterprise SaaS (20 boards). */
    private void fetchGreenhousePack3(List<Lead> out) throws Exception {
        String[][] boards = {
            {"crowdstrike", "CrowdStrike"}, {"zscaler", "Zscaler"}, {"rubrik", "Rubrik"},
            {"nuro", "Nuro"}, {"andurilindustries", "Anduril"}, {"waymo", "Waymo"},
            {"rivian", "Rivian"}, {"toast", "Toast"}, {"klaviyo", "Klaviyo"},
            {"hubspot", "HubSpot"}, {"zendesk", "Zendesk"}, {"docusign", "DocuSign"},
            {"box", "Box"}, {"grammarly", "Grammarly"}, {"canva", "Canva"},
            {"udemy", "Udemy"}, {"coursera", "Coursera"}, {"twitch", "Twitch"},
            {"niantic", "Niantic"}, {"mixpanel", "Mixpanel"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    /** Public Greenhouse JSON boards (Pack 4): Growth Startups & DevTools (20 boards). */
    private void fetchGreenhousePack4(List<Lead> out) throws Exception {
        String[][] boards = {
            {"mercury", "Mercury"}, {"benchling", "Benchling"}, {"lattice", "Lattice"},
            {"carta", "Carta"}, {"checkr", "Checkr"}, {"gong", "Gong"},
            {"braze", "Braze"}, {"fivetran", "Fivetran"}, {"dbtlabsinc", "dbt Labs"},
            {"temporaltechnologies", "Temporal"}, {"planetscale", "PlanetScale"},
            {"launchdarkly", "LaunchDarkly"}, {"pagerduty", "PagerDuty"}, {"snyk", "Snyk"},
            {"wiz", "Wiz"}, {"verkada", "Verkada"}, {"flexport", "Flexport"},
            {"webflow", "Webflow"}, {"rippling", "Rippling"}, {"plaid", "Plaid"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    /** Public Greenhouse JSON boards (Pack 5): Aerospace, Defense, Robotics & Infra (14 verified high-volume boards). */
    private void fetchGreenhousePack5(List<Lead> out) throws Exception {
        String[][] boards = {
            {"spacex", "SpaceX"}, {"andurilindustries", "Anduril"}, {"lucidmotors", "Lucid"},
            {"waymo", "Waymo"}, {"verkada", "Verkada"}, {"samsara", "Samsara"},
            {"mongodb", "MongoDB"}, {"purestorage", "Pure Storage"}, {"datadog", "Datadog"},
            {"okta", "Okta"}, {"rubrik", "Rubrik"}, {"nuro", "Nuro"},
            {"fastly", "Fastly"}, {"pagerduty", "PagerDuty"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    /** Public Greenhouse JSON boards (Pack 6): Fintech, SaaS, Gaming & Consumer (24 verified boards). */
    private void fetchGreenhousePack6(List<Lead> out) throws Exception {
        String[][] boards = {
            {"braze", "Braze"}, {"toast", "Toast"}, {"affirm", "Affirm"}, {"flexport", "Flexport"},
            {"fivetran", "Fivetran"}, {"riotgames", "Riot Games"}, {"oscar", "Oscar Health"},
            {"mozilla", "Mozilla"}, {"epicgames", "Epic Games"}, {"intercom", "Intercom"},
            {"klaviyo", "Klaviyo"}, {"fanduel", "FanDuel"}, {"asana", "Asana"},
            {"carta", "Carta"}, {"chime", "Chime"}, {"faire", "Faire"},
            {"mercury", "Mercury"}, {"sofi", "SoFi"}, {"twitch", "Twitch"},
            {"mixpanel", "Mixpanel"}, {"coursera", "Coursera"}, {"stockx", "StockX"},
            {"flatironhealth", "Flatiron Health"}, {"squarespace", "Squarespace"}
        };
        fetchGreenhouseBoards(boards, out, 3000);
    }

    private void fetchGreenhouseBoards(String[][] boards, final List<Lead> out, final int maxPerBoard) throws Exception {
        final java.util.concurrent.atomic.AtomicInteger ok = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicReference<Exception> lastErr = new java.util.concurrent.atomic.AtomicReference<>();
        final List<Lead> syncOut = Collections.synchronizedList(new ArrayList<Lead>());
        ExecutorService sub = Executors.newFixedThreadPool(Math.min(2, Math.max(1, boards.length)));
        final CountDownLatch latch = new CountDownLatch(boards.length);
        for (final String[] b : boards) {
            sub.submit(new Runnable() {
                public void run() {
                    try {
                        String body = httpGet("https://boards-api.greenhouse.io/v1/boards/" + b[0] + "/jobs?content=true", 4 * 1024 * 1024);
                        JSONObject json = new JSONObject(body);
                        JSONArray jobs = json.optJSONArray("jobs");
                        ok.incrementAndGet();
                        if (jobs == null) return;
                        int taken = 0;
                        for (int i = 0; i < jobs.length() && taken < maxPerBoard; i++) {
                            JSONObject j = jobs.optJSONObject(i);
                            if (j == null) continue;
                            String title = clean(j.optString("title"));
                            String tLow = title.toLowerCase(Locale.US);
                            if (!(tLow.contains("engineer") || tLow.contains("developer") || tLow.contains("software")
                                    || tLow.contains("frontend") || tLow.contains("backend") || tLow.contains("full")
                                    || tLow.contains("research") || tLow.contains("security") || tLow.contains("data")
                                    || tLow.contains("android") || tLow.contains("ios") || tLow.contains("ai")
                                    || tLow.contains("ml") || tLow.contains("platform") || tLow.contains("infra"))) {
                                continue;
                            }
                            Lead l = new Lead();
                            l.type = "gig";
                            l.source = b[1];
                            l.company = b[1];
                            l.title = title;
                            l.url = j.optString("absolute_url");
                            JSONObject loc = j.optJSONObject("location");
                            l.meta = loc != null ? clean(loc.optString("name")) : "";
                            String html = j.optString("content");
                            // Greenhouse encodes HTML entities in content; decode once before stripping tags
                            l.description = htmlToPlainText(decodeEntities(html));
                            l.payText = extractPayText(l.description);
                            l.payAmount = parsePayAmount(l.payText);
                            l.date = j.optString("updated_at");
                            l.postedAt = parseTime(l.date);
                            MainActivity.this.finalize(l);
                            if (!l.nonUsdCurrency) {
                                syncOut.add(l);
                                taken++;
                            }
                        }
                    } catch (Exception e) { lastErr.set(e); }
                    finally { latch.countDown(); }
                }
            });
        }
        try { latch.await(20, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        sub.shutdownNow();
        out.addAll(syncOut);
        if (ok.get() == 0 && lastErr.get() != null) throw lastErr.get();
    }

    /** Public Ashby HQ API (Pack 1): AI Labs & Frontier Startups (18 boards). */
    private void fetchAshbyPack(List<Lead> out) throws Exception {
        String[][] boards = {
            {"openai", "OpenAI"}, {"linear", "Linear"}, {"ramp", "Ramp"},
            {"notion", "Notion"}, {"retool", "Retool"}, {"elevenlabs", "ElevenLabs"},
            {"perplexity", "Perplexity"}, {"modal", "Modal"}, {"posthog", "PostHog"},
            {"supabase", "Supabase"}, {"deel", "Deel"}, {"vanta", "Vanta"},
            {"anysphere", "Cursor"}, {"cohere", "Cohere"}, {"harvey", "Harvey"},
            {"glean", "Glean"}, {"character", "Character.AI"}, {"runway", "Runway"},
            {"clickhouse", "ClickHouse"}, {"sierra", "Sierra"}, {"cognition", "Cognition"},
            {"decagon", "Decagon"}, {"temporal", "Temporal"}, {"cursor", "Cursor"},
            {"suno", "Suno"}, {"writer", "Writer"}, {"sentry", "Sentry"},
            {"render", "Render"}, {"replit", "Replit"}, {"abridge", "Abridge"},
            {"pika", "Pika"}, {"elicit", "Elicit"}, {"resend", "Resend"},
            {"plaid", "Plaid"}, {"apollo", "Apollo"}, {"kalshi", "Kalshi"},
            {"deepgram", "Deepgram"}, {"plane", "Plane"}, {"dust", "Dust"},
            {"braintrust", "Braintrust"}, {"polymarket", "Polymarket"}, {"sanity", "Sanity"},
            {"livekit", "LiveKit"}, {"workos", "WorkOS"}, {"attio", "Attio"},
            {"cartesia", "Cartesia"}, {"warp", "Warp"}, {"midjourney", "Midjourney"},
            {"e2b", "E2B"}, {"phantom", "Phantom"}, {"krea", "Krea"}
        };
        fetchAshbyBoards(boards, out, 1000);
    }

    /** Public Ashby HQ API (Pack 2): High-Growth DevTools & Infra (18 boards). */
    private void fetchAshbyPack2(List<Lead> out) throws Exception {
        String[][] boards = {
            {"watershed", "Watershed"}, {"ironclad", "Ironclad"}, {"zip", "Zip"},
            {"clay", "Clay"}, {"ashby", "Ashby"}, {"hex", "Hex"},
            {"baseten", "Baseten"}, {"langchain", "LangChain"}, {"pinecone", "Pinecone"},
            {"weaviate", "Weaviate"}, {"replicate", "Replicate"}, {"together", "Together AI"},
            {"wandb", "Weights & Biases"}, {"crusoe", "Crusoe"}, {"quora", "Quora"},
            {"stytch", "Stytch"}, {"mercor", "Mercor"}, {"neon", "Neon"}
        };
        fetchAshbyBoards(boards, out, 1000);
    }

    /** Public Ashby JSON boards (Pack 3): AI Labs & High-Growth DevTools (20 verified boards). */
    private void fetchAshbyPack3(List<Lead> out) throws Exception {
        String[][] boards = {
            {"perplexity", "Perplexity"}, {"plaid", "Plaid"}, {"cohere", "Cohere"},
            {"cognition", "Cognition"}, {"baseten", "Baseten"}, {"elevenlabs", "ElevenLabs"},
            {"fireworks", "Fireworks AI"}, {"langchain", "LangChain"}, {"lambda", "Lambda"},
            {"cursor", "Cursor"}, {"supabase", "Supabase"}, {"vanta", "Vanta"},
            {"modal", "Modal"}, {"writer", "Writer"}, {"watershed", "Watershed"},
            {"replit", "Replit"}, {"linear", "Linear"}, {"midjourney", "Midjourney"},
            {"character", "Character.AI"}, {"resend", "Resend"}
        };
        fetchAshbyBoards(boards, out, 1000);
    }

    private void fetchAshbyBoards(String[][] boards, final List<Lead> out, final int maxPerBoard) throws Exception {
        final java.util.concurrent.atomic.AtomicInteger ok = new java.util.concurrent.atomic.AtomicInteger(0);
        final java.util.concurrent.atomic.AtomicReference<Exception> lastErr = new java.util.concurrent.atomic.AtomicReference<>();
        final List<Lead> syncOut = Collections.synchronizedList(new ArrayList<Lead>());
        ExecutorService sub = Executors.newFixedThreadPool(Math.min(2, Math.max(1, boards.length)));
        final CountDownLatch latch = new CountDownLatch(boards.length);
        for (final String[] b : boards) {
            sub.submit(new Runnable() {
                public void run() {
                    try {
                        String body = httpGet("https://api.ashbyhq.com/posting-api/job-board/" + b[0] + "?includeCompensation=true", 4 * 1024 * 1024);
                        JSONObject json = new JSONObject(body);
                        JSONArray jobs = json.optJSONArray("jobs");
                        ok.incrementAndGet();
                        if (jobs == null) return;
                        int taken = 0;
                        for (int i = 0; i < jobs.length() && taken < maxPerBoard; i++) {
                            JSONObject j = jobs.optJSONObject(i);
                            if (j == null) continue;
                            String title = clean(j.optString("title"));
                            String tLow = title.toLowerCase(Locale.US);
                            if (!(tLow.contains("engineer") || tLow.contains("developer") || tLow.contains("software")
                                    || tLow.contains("frontend") || tLow.contains("backend") || tLow.contains("full")
                                    || tLow.contains("research") || tLow.contains("security") || tLow.contains("data")
                                    || tLow.contains("android") || tLow.contains("ios") || tLow.contains("ai")
                                    || tLow.contains("ml") || tLow.contains("platform") || tLow.contains("infra"))) {
                                continue;
                            }
                            Lead l = new Lead();
                            l.type = "gig";
                            l.source = b[1];
                            l.company = b[1];
                            l.title = title;
                            l.url = j.optString("jobUrl");
                            if (empty(l.url)) l.url = j.optString("applyUrl");
                            String loc = clean(j.optString("location"));
                            boolean rem = j.optBoolean("isRemote", false);
                            String emp = clean(j.optString("employmentType"));
                            l.meta = loc + (rem ? " | Remote" : "") + (empty(emp) ? "" : " | " + emp);
                            String descHtml = j.optString("descriptionHtml");
                            l.description = !empty(descHtml) ? htmlToPlainText(descHtml) : clean(j.optString("descriptionPlain"));

                            // Extract structured Ashby compensation (base salary + bonus + equity)
                            JSONObject comp = j.optJSONObject("compensation");
                            if (comp != null) {
                                String compSummary = clean(comp.optString("compensationTierSummary"));
                                if (!empty(compSummary) && !l.description.contains(compSummary)) {
                                    if (!"null".equalsIgnoreCase(compSummary.trim())) l.description = "Compensation: " + compSummary + "\n\n" + l.description;
                                }
                                JSONArray tiers = comp.optJSONArray("compensationTiers");
                                if (tiers != null && tiers.length() > 0) {
                                    JSONObject tier = tiers.optJSONObject(0);
                                    JSONArray comps = tier != null ? tier.optJSONArray("components") : null;
                                    if (comps != null) {
                                        for (int k = 0; k < comps.length(); k++) {
                                            JSONObject c = comps.optJSONObject(k);
                                            if (c == null) continue;
                                            String cType = clean(c.optString("compensationType")).toLowerCase(Locale.US);
                                            double lo = c.optDouble("minValue", 0);
                                            double hi = c.optDouble("maxValue", 0);
                                            String cur = c.optString("currencyCode", "USD");
                                            String interval = c.optString("interval", "1 YEAR");
                                            if (cType.contains("salary") || cType.contains("base")) {
                                                applyStructuredSalary(l, lo, hi, cur, interval);
                                            } else if (cType.contains("bonus") && (lo > 0 || hi > 0)) {
                                                long val = Math.round(hi > 0 ? hi : lo);
                                                l.annualBonus = "$" + fmtNum(val) + " bonus";
                                            } else if (cType.contains("equity") && (lo > 0 || hi > 0)) {
                                                long val = Math.round(hi > 0 ? hi : lo);
                                                l.equityInfo = val <= 10 ? (val + "% equity") : ("$" + fmtNum(val) + " equity");
                                            }
                                        }
                                    }
                                }
                            }
                            if (!hasPay(l)) {
                                l.payText = extractPayText(l.description);
                                l.payAmount = parsePayAmount(l.payText);
                            }
                            l.date = j.optString("publishedAt");
                            l.postedAt = parseTime(l.date);
                            MainActivity.this.finalize(l);
                            if (!l.nonUsdCurrency) {
                                syncOut.add(l);
                                taken++;
                            }
                        }
                    } catch (Exception e) { lastErr.set(e); }
                    finally { latch.countDown(); }
                }
            });
        }
        try { latch.await(20, java.util.concurrent.TimeUnit.SECONDS); } catch (InterruptedException ignored) {}
        sub.shutdownNow();
        out.addAll(syncOut);
        if (ok.get() == 0 && lastErr.get() != null) throw lastErr.get();
    }

    /** Public Lever postings API: 20 US tech & autonomy companies. */
    private void fetchLeverPack(List<Lead> out) throws Exception {
        String[][] boards = {
            {"plaid", "Plaid"}, {"palantir", "Palantir"}, {"netlify", "Netlify"},
            {"flexport", "Flexport"}, {"spotify", "Spotify"}, {"wealthfront", "Wealthfront"},
            {"benchling", "Benchling"}, {"verkada", "Verkada"}, {"whoop", "WHOOP"},
            {"mistral", "Mistral AI"}, {"zoox", "Zoox"}, {"shieldai", "Shield AI"},
            {"appliedintuition", "Applied Intuition"}, {"kodiak", "Kodiak"},
            {"relativity", "Relativity Space"}, {"joby", "Joby Aviation"},
            {"ro", "Ro"}, {"hinge", "Hinge"}, {"color", "Color"}
        };
        int ok = 0;
        Exception lastErr = null;
        for (String[] b : boards) {
            try {
                String body = httpGet("https://api.lever.co/v0/postings/" + b[0] + "?mode=json", 3 * 1024 * 1024);
                JSONArray jobs = new JSONArray(body);
                ok++;
                int taken = 0;
                for (int i = 0; i < jobs.length() && taken < 150; i++) {
                    JSONObject j = jobs.optJSONObject(i);
                    if (j == null) continue;
                    String title = clean(j.optString("text"));
                    String tLow = title.toLowerCase(Locale.US);
                    if (!(tLow.contains("engineer") || tLow.contains("developer") || tLow.contains("software")
                            || tLow.contains("frontend") || tLow.contains("backend") || tLow.contains("full")
                            || tLow.contains("security") || tLow.contains("data") || tLow.contains("android")
                            || tLow.contains("ios") || tLow.contains("ml") || tLow.contains("ai"))) {
                        continue;
                    }
                    Lead l = new Lead();
                    l.type = "gig";
                    l.source = b[1];
                    l.company = b[1];
                    l.title = title;
                    l.url = j.optString("hostedUrl");
                    JSONObject cats = j.optJSONObject("categories");
                    String loc = cats != null ? clean(cats.optString("location")) : "";
                    String commit = cats != null ? clean(cats.optString("commitment")) : "";
                    String wp = clean(j.optString("workplaceType"));
                    l.meta = loc + (empty(wp) ? "" : " | " + wp) + (empty(commit) ? "" : " | " + commit);

                    StringBuilder desc = new StringBuilder();
                    String intro = clean(j.optString("descriptionPlain"));
                    if (!empty(intro)) desc.append(intro);
                    JSONArray lists = j.optJSONArray("lists");
                    if (lists != null) {
                        for (int k = 0; k < lists.length(); k++) {
                            JSONObject sec = lists.optJSONObject(k);
                            if (sec == null) continue;
                            String heading = clean(sec.optString("text"));
                            if (!empty(heading)) desc.append("\n\n").append(heading).append("\n");
                            desc.append(htmlToPlainText(sec.optString("content")));
                        }
                    }
                    String add = clean(j.optString("additionalPlain"));
                    if (!empty(add)) desc.append("\n\n").append(add);
                    l.description = normalizeBody(desc.toString());

                    JSONObject sr = j.optJSONObject("salaryRange");
                    if (sr != null) {
                        String cur = sr.optString("currency", "USD");
                        applyStructuredSalary(l, sr.optDouble("min", 0), sr.optDouble("max", 0),
                            cur, sr.optString("interval", "per-year-salary"));
                        if (!empty(cur) && !"USD".equalsIgnoreCase(cur) && !"$".equals(cur)) {
                            l.nonUsdCurrency = true;
                        }
                    }
                    if (!hasPay(l)) {
                        l.payText = extractPayText(l.description);
                        l.payAmount = parsePayAmount(l.payText);
                    }
                    l.postedAt = j.optLong("createdAt", 0);
                    l.date = isoFrom(l.postedAt);
                    finalize(l);
                    if (!l.nonUsdCurrency) {
                        out.add(l);
                        taken++;
                    }
                }
            } catch (Exception e) { lastErr = e; }
        }
        if (ok == 0 && lastErr != null) throw lastErr;
    }

    /**
     * Real HN jobs live in the monthly "Ask HN: Who is hiring?" thread posted by the
     * `whoishiring` bot — each top-level comment is one job. (Story keyword search just
     * returns Show HN / discussion noise, so we don't use it.)
     */
    private void fetchHackerNews(List<Lead> out) throws Exception {
        JSONObject s = new JSONObject(httpGet(
            "https://hn.algolia.com/api/v1/search_by_date?tags=story,author_whoishiring&hitsPerPage=10"));
        JSONArray hits = s.optJSONArray("hits");
        if (hits == null) return;
        String threadId = null;
        for (int i = 0; i < hits.length(); i++) {
            JSONObject h = hits.getJSONObject(i);
            if (h.optString("title").toLowerCase(Locale.US).contains("who is hiring")) {
                threadId = h.optString("objectID");
                break;
            }
        }
        if (threadId == null) return;
        JSONObject item = new JSONObject(httpGet("https://hn.algolia.com/api/v1/items/" + threadId));
        JSONArray kids = item.optJSONArray("children");
        if (kids == null) return;
        for (int i = 0; i < kids.length(); i++) {
            JSONObject c = kids.optJSONObject(i);
            if (c == null) continue;
            String html = c.optString("text");
            if (empty(html)) continue;
            String plain = htmlToPlainText(html);
            String header = plain.split("\\n")[0].trim();
            // Real postings use the "Company | Location | REMOTE | role | ..." pipe format.
            // Comments without it are thread commentary — skip them.
            String[] seg = header.split("\\s*\\|\\s*");
            if (seg.length < 3 || header.length() < 8) continue;
            Lead l = new Lead();
            l.type = "gig"; l.source = "HN Who's Hiring";
            l.company = cleanCompany(seg[0]);
            String role = pickRoleSegment(seg);
            l.title = role.isEmpty() ? l.company : l.company + " — " + role;
            l.meta = clean(seg[1]);
            l.url = firstUrl(html);
            if (empty(l.url)) l.url = "https://news.ycombinator.com/item?id=" + c.optString("id");
            l.description = plain;
            l.payText = extractPayText(plain);
            l.payAmount = parsePayAmount(l.payText);
            l.postedAt = c.optLong("created_at_i", 0) * 1000L;
            l.date = isoFrom(l.postedAt);
            finalize(l);
            out.add(l);
        }
    }

    private static final Pattern ROLE_RE = Pattern.compile("(?i)engineer|developer|designer|"
        + "scientist|devops|sre|architect|programmer|full ?stack|frontend|front-end|backend|"
        + "back-end|data|machine learning|\\bml\\b|\\bai\\b|product|qa|analyst|hacker|founding");

    /** Strip inline URLs and empty parens that HN posters cram into the company field. */
    private String cleanCompany(String s) {
        return clean(s)
            .replaceAll("\\(?\\s*https?://\\S+\\s*\\)?", "")
            .replaceAll("\\(\\s*\\)", "")
            .replaceAll("\\s{2,}", " ").trim();
    }

    /** From an HN header's pipe segments, pick the one that reads like a job role. */
    private String pickRoleSegment(String[] seg) {
        for (int i = 1; i < seg.length; i++) {
            String x = clean(seg[i]);
            if (x.length() < 3 || x.length() > 70) continue;
            String low = x.toLowerCase(Locale.US);
            if (low.contains("remote") || low.contains("onsite") || low.contains("full") || low.contains("http"))
                continue;
            if (ROLE_RE.matcher(low).find()) return x;
        }
        return "";
    }

    private String firstUrl(String html) {
        Matcher m = Pattern.compile("href=\"(https?://[^\"]+)\"").matcher(html == null ? "" : html);
        while (m.find()) {
            String u = m.group(1);
            if (!u.contains("news.ycombinator.com")) return u;
        }
        return "";
    }

    /**
     * Real, claimable OSS bounties = issues that carry an actual bounty LABEL (Algora/Polar
     * conventions), not just any issue that happens to mention a dollar sign.
     */
    private void fetchBugBounties(List<Lead> out) throws Exception {
        // 1. Live Bugcrowd paid programs
        try {
            JSONArray bc = new JSONArray(httpGet("https://raw.githubusercontent.com/arkadiyt/bounty-targets-data/main/data/bugcrowd_data.json", 4 * 1024 * 1024));
            int taken = 0;
            for (int i = 0; i < bc.length() && taken < 80; i++) {
                JSONObject x = bc.optJSONObject(i);
                if (x == null) continue;
                int maxP = x.optInt("max_payout", 0);
                String url = x.optString("url", "");
                if (maxP <= 0 || empty(url)) continue;
                String name = clean(x.optString("name", "Bugcrowd Program"));
                Lead l = new Lead();
                l.type = "bounty";
                l.source = "Bugcrowd";
                l.company = name;
                l.title = name + " — Bug Bounty (Up to $" + String.format(Locale.US, "%,d", maxP) + ")";
                l.url = url;
                l.meta = "Bugcrowd · Paid Bounty · Remote";
                l.description = "Live Bugcrowd paid bounty program for " + name + ". Max payout: $" + String.format(Locale.US, "%,d", maxP) + ".";
                l.payText = "Up to $" + String.format(Locale.US, "%,d", maxP) + " bounty";
                l.payAmount = maxP;
                l.isRemote = true;
                l.postedAt = System.currentTimeMillis();
                finalize(l);
                out.add(l);
                taken++;
            }
        } catch (Exception ignored) {}

        // 2. Live HackerOne paid open programs
        try {
            JSONArray h1 = new JSONArray(httpGet("https://raw.githubusercontent.com/arkadiyt/bounty-targets-data/main/data/hackerone_data.json", 4 * 1024 * 1024));
            int taken = 0;
            for (int i = 0; i < h1.length() && taken < 80; i++) {
                JSONObject x = h1.optJSONObject(i);
                if (x == null || !x.optBoolean("offers_bounties", false)) continue;
                if (!"open".equalsIgnoreCase(x.optString("submission_state", ""))) continue;
                String url = x.optString("url", "");
                if (empty(url)) {
                    String h = x.optString("handle", "");
                    if (!empty(h)) url = "https://hackerone.com/" + h;
                }
                if (empty(url)) continue;
                String name = clean(x.optString("name", "HackerOne Program"));
                Lead l = new Lead();
                l.type = "bounty";
                l.source = "HackerOne";
                l.company = name;
                l.title = name + " — Paid Bug Bounty Program";
                l.url = url;
                l.meta = "HackerOne · Paid Bounty · Remote";
                l.description = "Active HackerOne paid bug bounty program for " + name + ".";
                l.payText = "Paid Bounty";
                l.isRemote = true;
                l.postedAt = System.currentTimeMillis();
                finalize(l);
                out.add(l);
                taken++;
            }
        } catch (Exception ignored) {}
    }

    private void fetchGitHubBounties(List<Lead> out) throws Exception {
        String[] queries = new String[]{
            "is:issue is:open label:bounty",
            "is:issue is:open label:\"💎 Bounty\",\"💰 Bounty\",\"💵 Bounty\",\"Algora: Bounty\""
        };
        int ok = 0;
        Exception lastErr = null;
        for (String query : queries) {
            try {
                String q = URLEncoder.encode(query, "UTF-8");
                JSONObject json = new JSONObject(httpGet("https://api.github.com/search/issues?q=" + q
                    + "&sort=created&order=desc&per_page=50"));
                ok++;
                JSONArray items = json.optJSONArray("items");
                if (items == null) continue;
                for (int i = 0; i < items.length(); i++) {
                    JSONObject j = items.getJSONObject(i);
                    Lead l = new Lead();
                    l.type = "oss"; l.source = "GitHub bounty";
                    l.title = clean(j.optString("title"));
                    l.company = repoName(j.optString("repository_url"));
                    l.url = j.optString("html_url");
                    l.meta = "Claimable bounty";
                    l.description = markdownToPlainText(j.optString("body"));
                    l.payText = extractPayText(l.title + " " + l.description);
                    if (empty(l.payText)) l.payText = "Bounty (open)";
                    l.payAmount = parsePayAmount(l.payText);
                    l.date = j.optString("created_at");
                    l.postedAt = parseTime(l.date);
                    finalize(l);
                    out.add(l);
                }
            } catch (Exception e) { lastErr = e; }
        }
        if (ok == 0 && lastErr != null) throw lastErr;
    }

    private void finalize(Lead l) {
        l.id = idOf(l);
        l.seniorRole = isSeniorRole(l);
        l.irrelevantRole = isIrrelevantGig(l);
        l.junk = isJunk(l);
        extractCompAndWorkMetadata(l);
        if (l.description != null && l.description.length() > 850) {
            l.description = l.description.substring(0, 850);
        }
    }

    /** Extract bonuses, sign-on, stock options/RSUs, concrete $ estimates, Est. TC, YoE, US/remote/type. */
    private void extractCompAndWorkMetadata(Lead l) {
        String raw = (l.title == null ? "" : l.title) + " " + (l.meta == null ? "" : l.meta)
            + " " + (l.description == null ? "" : l.description);
        String low = raw.toLowerCase(Locale.US);
        String coLow = ((l.company == null ? "" : l.company) + " " + (l.source == null ? "" : l.source)).toLowerCase(Locale.US);

        // 0. Parse exact Base Min / Max / Midpoint from payText
        parseBaseRange(l);
        boolean isTier1 = coLow.contains("stripe") || coLow.contains("anthropic") || coLow.contains("openai")
            || coLow.contains("databricks") || coLow.contains("airbnb") || coLow.contains("coinbase")
            || coLow.contains("figma") || coLow.contains("doordash") || coLow.contains("robinhood")
            || coLow.contains("roblox") || coLow.contains("reddit") || coLow.contains("pinterest")
            || coLow.contains("lyft") || coLow.contains("instacart") || coLow.contains("dropbox")
            || coLow.contains("gitlab") || coLow.contains("cloudflare") || coLow.contains("palantir")
            || coLow.contains("spotify") || coLow.contains("scale") || coLow.contains("cursor")
            || coLow.contains("perplexity") || coLow.contains("ramp") || coLow.contains("brex")
            || coLow.contains("vercel") || coLow.contains("notion") || coLow.contains("linear");

        // 1. Annual / Performance Bonus (exact $ or % -> concrete dollar estimate)
        l.bonusEst = 0;
        l.bonusIsEst = false;
        String existingBonus = l.annualBonus == null ? "" : l.annualBonus.trim();
        l.annualBonus = existingBonus;
        if (empty(l.annualBonus)) {
            Matcher annPct = RX_ANN_PCT.matcher(raw);
            Matcher annDol = RX_ANN_DOL.matcher(raw);
            if (annPct.find()) {
                double pct = 0;
                try { pct = Double.parseDouble(annPct.group(1)); } catch (Exception ignored) {}
                if (pct > 0 && pct <= 50) {
                    if (l.baseMid > 0) {
                        l.bonusEst = (int) Math.round(l.baseMid * (pct / 100.0));
                        l.annualBonus = clean(annPct.group(1)) + "% (~$" + fmtK(l.bonusEst) + "/yr)";
                    } else {
                        l.annualBonus = clean(annPct.group(1)) + "% bonus";
                    }
                }
            } else if (annDol.find()) {
                int amt = parseScaledMoney(annDol.group(1), annDol.group(2));
                if (amt >= 1000 && amt <= 250000) {
                    l.bonusEst = amt;
                    l.annualBonus = "$" + fmtK(amt) + " bonus";
                }
            } else if (low.contains("annual bonus") || low.contains("performance bonus")
                    || low.contains("target bonus") || low.contains("quarterly bonus")
                    || low.contains("cash bonus") || low.contains("discretionary bonus")) {
                String lbl = low.contains("performance bonus") ? "Perf bonus"
                    : (low.contains("quarterly bonus") ? "Quarterly bonus" : "Annual bonus");
                if (l.baseMid >= 50000) {
                    int pct = isTier1 ? 15 : 10;
                    l.bonusEst = Math.round(l.baseMid * (pct / 100f));
                    l.bonusIsEst = true;
                    l.annualBonus = lbl + " (Est. " + pct + "% · ~$" + fmtK(l.bonusEst) + ")";
                } else {
                    l.annualBonus = lbl;
                }
            }
        } else {
            int parsed = parsePayAmount(l.annualBonus);
            if (parsed >= 1000 && parsed <= 250000) l.bonusEst = parsed;
        }

        // 2. Sign-On / Signing Bonus (exact $ or calibrated estimate if mentioned)
        l.signOnEst = 0;
        l.signOnIsEst = false;
        l.signOnBonus = "";
        Matcher signM = RX_SIGN_DOL.matcher(raw);
        if (signM.find()) {
            int amt = parseScaledMoney(signM.group(1), signM.group(2));
            if (amt >= 1000 && amt <= 250000) {
                l.signOnEst = amt;
                l.signOnBonus = "$" + fmtK(amt) + " sign-on";
            }
        } else if (low.contains("sign-on bonus") || low.contains("sign on bonus")
                || low.contains("signing bonus")) {
            l.signOnEst = isTier1 ? 25000 : 10000;
            l.signOnIsEst = true;
            l.signOnBonus = "Sign-on (Est. ~$" + fmtK(l.signOnEst) + ")";
        }

        // 3. Stock Options / Equity / RSUs / ESOP (exact $/yr, 4-yr grant, % or tier-calibrated estimate)
        l.equityEst = 0;
        l.equityIsEst = false;
        String existingEq = l.equityInfo == null ? "" : l.equityInfo.trim();
        l.equityInfo = existingEq;
        if (empty(l.equityInfo)) {
            Matcher eqDol = RX_EQ_DOL.matcher(raw);
            Matcher eqPct = RX_EQ_PCT.matcher(raw);
            if (eqDol.find()) {
                int amt = parseScaledMoney(eqDol.group(1), eqDol.group(2));
                if (amt >= 2000 && amt <= 2000000) {
                    boolean fourYr = low.contains("over 4 year") || low.contains("4-year") || low.contains("4 year") || amt >= 180000;
                    l.equityEst = fourYr ? (amt / 4) : amt;
                    l.equityInfo = fourYr
                        ? ("$" + fmtK(amt) + "/4yr (~$" + fmtK(l.equityEst) + "/yr)")
                        : ("$" + fmtK(l.equityEst) + "/yr equity");
                }
            } else if (eqPct.find()) {
                l.equityInfo = clean(eqPct.group(1)) + " equity";
                if (l.baseMid >= 50000) {
                    l.equityEst = Math.round(l.baseMid * (isTier1 ? 0.28f : 0.15f));
                    l.equityIsEst = true;
                }
            } else if (low.contains("stock option") || low.contains("rsu") || low.contains("esop")
                    || low.contains("equity package") || low.contains("equity grant")
                    || low.contains("meaningful equity") || low.contains("competitive equity")
                    || RX_EQ_WORD.matcher(low).find()) {
                String eqKind = low.contains("rsu") ? "RSUs"
                    : (low.contains("stock option") ? "Options"
                    : (low.contains("esop") ? "ESOP" : "Equity"));
                if (l.baseMid >= 50000) {
                    float mult = isTier1 ? (l.baseMid >= 165000 ? 0.32f : 0.24f) : 0.15f;
                    l.equityEst = Math.round(l.baseMid * mult);
                    l.equityIsEst = true;
                    l.equityInfo = eqKind + " (Est. ~$" + fmtK(l.equityEst) + "/yr)";
                } else {
                    l.equityInfo = eqKind;
                }
            }
        } else {
            int parsed = parsePayAmount(l.equityInfo);
            if (parsed >= 2000 && parsed <= 2000000) {
                l.equityEst = parsed >= 250000 ? (parsed / 4) : parsed;
            }
        }

        // Compute Estimated Annual Total Comp (Base Mid + Annual Bonus + Annualized Equity)
        l.totalCompEst = l.baseMid >= 40000 ? (l.baseMid + l.bonusEst + l.equityEst) : 0;

        // 4. Additional Comp Perks (401k match %, profit sharing, relocation)
        List<String> perks = new ArrayList<>();
        Matcher k401 = RX_401K.matcher(raw);
        if (k401.find()) perks.add(clean(k401.group(1)));
        else if (low.contains("401k") || low.contains("401(k)")) perks.add("401(k) match");
        if (low.contains("profit sharing") || low.contains("profit-sharing")) perks.add("Profit sharing");
        if (low.contains("relocation")) perks.add("Relocation");
        l.perksInfo = join(perks, " · ");

        // 5. Remote Detection (preserve structured API/MegaIndex remote boolean, and NEVER mark Hybrid/On-site as Remote!)
        boolean preRemote = l.isRemote;
        String srcLow = (l.source == null ? "" : l.source).toLowerCase(Locale.US);
        String locHeaderLow = ((l.meta == null ? "" : l.meta) + " " + (l.title == null ? "" : l.title)).toLowerCase(Locale.US);
        boolean remoteSource = srcLow.contains("remotive") || srcLow.contains("remoteok")
            || srcLow.contains("jobicy") || srcLow.contains("himalayas") || srcLow.contains("weworkremotely")
            || srcLow.contains("working nomads") || !"gig".equals(l.type);
        boolean explicitlyNotRemote = locHeaderLow.contains("not remote") || locHeaderLow.contains("no remote")
            || low.contains("not a remote") || low.contains("this role is not remote")
            || low.contains("on-site only") || low.contains("onsite only") || low.contains("in-office only");
        boolean headerHybridOrOnsite = locHeaderLow.contains("hybrid") || locHeaderLow.contains("on-site")
            || locHeaderLow.contains("onsite") || locHeaderLow.contains("in-office")
            || locHeaderLow.contains("in office") || locHeaderLow.contains("in person");
        boolean headerHasRemoteOpt = locHeaderLow.contains("or remote") || locHeaderLow.contains("remote, us")
            || locHeaderLow.contains("remote (u.s") || locHeaderLow.contains("remote - us")
            || locHeaderLow.contains("| remote") || locHeaderLow.contains("remote /") || locHeaderLow.contains("/ remote");
        boolean locSaysRemote = locHeaderLow.contains("remote") || locHeaderLow.contains("work from home")
            || locHeaderLow.contains("wfh") || locHeaderLow.contains("anywhere")
            || locHeaderLow.contains("virtual") || locHeaderLow.contains("distributed");
        boolean descExplicitRemote = low.contains("100% remote") || low.contains("fully remote")
            || low.contains("remote-first") || low.contains("remote first") || low.contains("work remotely");
        l.isRemote = !explicitlyNotRemote && (!headerHybridOrOnsite || headerHasRemoteOpt)
            && (preRemote || remoteSource || locSaysRemote || (!headerHybridOrOnsite && descExplicitRemote));

        // 6. US-Only / US-Eligible Detection (trust location header/title FIRST so foreign roles aren't overridden by EEO body text!)
        String locText = ((l.meta == null ? "" : l.meta) + " " + (l.title == null ? "" : l.title)).toLowerCase(Locale.US);
        boolean nonUsRestricted = locText.contains("eu only") || locText.contains("europe only")
            || locText.contains("uk only") || locText.contains("emea only")
            || locText.contains("germany only") || locText.contains("canada only")
            || locText.contains("india only") || locText.contains("apac only")
            || locText.contains("latam only") || locText.contains("australia only")
            || locText.contains("outside the us") || locText.contains("non-us");
        boolean foreignLoc = RX_NON_US_LOC.matcher(locText).find();
        boolean usLocHeader = RX_US_LOC_HDR.matcher(locText).find();
        boolean foreignOnly = nonUsRestricted || (foreignLoc && !usLocHeader);
        boolean usMatch = !foreignOnly && (usLocHeader || (!foreignLoc && (low.contains("us-based") || low.contains("us based") || low.contains("united states"))));
        boolean worldwide = !foreignOnly && (locText.contains("worldwide") || locText.contains("anywhere")
            || locText.contains("global"));
        l.usExplicit = !foreignOnly && (usMatch || (l.isRemote && !foreignLoc && locText.contains("us")));
        l.usEligible = !foreignOnly && (usMatch || worldwide);

        // 7. Employment Type: Full-Time vs Part-Time (salaried >= $50k/yr roles are Full-Time unless title/meta says part-time!)
        if ("gig".equals(l.type)) {
            String titleMeta = ((l.title == null ? "" : l.title) + " " + (l.meta == null ? "" : l.meta)).toLowerCase(Locale.US);
            boolean explicitPart = titleMeta.contains("part-time") || titleMeta.contains("part time")
                || titleMeta.contains("contract") || titleMeta.contains("freelance") || titleMeta.contains("hourly")
                || (l.payAmount < 50000 && (low.contains("part-time") || low.contains("part time") || low.contains("20 hrs")));
            boolean explicitFull = titleMeta.contains("full-time") || titleMeta.contains("full time")
                || l.payAmount >= 50000 || low.contains("full-time") || low.contains("full time")
                || low.contains("salaried") || low.contains("permanent");
            if (explicitPart && !titleMeta.contains("full-time") && !titleMeta.contains("full time")) {
                l.employmentType = "part";
            } else if (explicitFull) {
                l.employmentType = "full";
            } else {
                l.employmentType = "";
            }
        } else {
            l.employmentType = "";
        }

        // 8. Extract concrete Tech Stack & Experience Level (YoE) preserving richer Mega-Index extractions!
        if (empty(l.techStack)) {
            List<String> foundStack = new ArrayList<>();
            for (int si = 0; si < STACK_DICT.length; si++) {
                if (foundStack.size() >= 5) break;
                if (STACK_PATTERNS[si] == null) {
                    if (low.contains(STACK_DICT[si][0])) foundStack.add(STACK_DICT[si][1]);
                } else if (STACK_PATTERNS[si].matcher(low).find()) {
                    foundStack.add(STACK_DICT[si][1]);
                }
            }
            l.techStack = join(foundStack, " · ");
        }

        int preMinYoe = l.minYoe, preMaxYoe = l.maxYoe;
        l.expLevel = "";
        l.minYoe = -1;
        l.maxYoe = -1;
        String tLow2 = (l.title == null ? "" : l.title).toLowerCase(Locale.US);
        boolean isMgmt = RX_MGMT.matcher(tLow2).find();
        boolean isInternOrJunior = RX_INTERN.matcher(tLow2).find();
        if (isMgmt) l.roleLevel = "management";
        else if (isInternOrJunior) l.roleLevel = "junior";
        else if (RX_LVL_PRINCIPAL.matcher(tLow2).find()) l.roleLevel = "principal";
        else if (RX_LVL_STAFF.matcher(tLow2).find()) l.roleLevel = "staff";
        else if (RX_LVL_SENIOR.matcher(tLow2).find()) l.roleLevel = "senior";
        else l.roleLevel = "regular";

        // Reject non-engineering roles (PM, TPM, Designer, Sales/GTM, Ops, Support, HR, Finance, Solutions/Pre-Sales)
        if ("gig".equals(l.type) && !tLow2.contains("software engineer")) {
            if (RX_NON_ENG_ROLE.matcher(tLow2).find()) {
                l.irrelevantRole = true;
            }
        }

        Matcher yoeRange = RX_YOE_RANGE.matcher(raw);
        Matcher yoeSingle = RX_YOE_SINGLE.matcher(raw);
        if (isInternOrJunior) {
            l.minYoe = 0; l.maxYoe = 2; l.expLevel = "0–2 yrs";
        } else if (preMinYoe >= 0) {
            l.minYoe = preMinYoe;
            l.maxYoe = Math.max(preMinYoe, preMaxYoe);
            l.expLevel = l.maxYoe > l.minYoe ? (l.minYoe + "–" + l.maxYoe + " yrs") : (l.minYoe + "+ yrs");
        } else if (yoeRange.find()) {
            try {
                int y1 = Integer.parseInt(yoeRange.group(1));
                int y2 = Integer.parseInt(yoeRange.group(2));
                if (y1 <= 15) {
                    l.minYoe = y1;
                    l.maxYoe = Math.min(18, Math.max(y1, y2));
                    l.expLevel = l.minYoe + "–" + l.maxYoe + " yrs";
                }
            } catch (Exception ignored) {}
        } else if (yoeSingle.find()) {
            try {
                int y1 = Integer.parseInt(yoeSingle.group(1));
                if (y1 <= 15) {
                    l.minYoe = y1;
                    l.maxYoe = Math.min(18, y1 + 2);
                    l.expLevel = l.minYoe + "+ yrs";
                }
            } catch (Exception ignored) {}
        }
        if (!isInternOrJunior && l.minYoe >= 0) {
            if ("principal".equals(l.roleLevel) && l.minYoe < 8) {
                l.minYoe = 8; l.maxYoe = Math.max(12, l.maxYoe); l.expLevel = "8+ yrs";
            } else if ("staff".equals(l.roleLevel) && l.minYoe < 6) {
                l.minYoe = 6; l.maxYoe = Math.max(9, l.maxYoe); l.expLevel = "6+ yrs";
            } else if ("senior".equals(l.roleLevel) && l.minYoe < 4) {
                l.minYoe = 4; l.maxYoe = Math.max(7, l.maxYoe); l.expLevel = "4–7 yrs";
            }
        }
        if (l.minYoe < 0) {
            if (tLow2.contains("principal") || tLow2.contains("distinguished") || tLow2.contains("fellow")) {
                l.minYoe = 9; l.maxYoe = 14; l.expLevel = "9+ yrs";
            } else if (tLow2.contains("staff") || tLow2.contains("architect") || tLow2.contains("director") || isMgmt) {
                l.minYoe = 7; l.maxYoe = 10; l.expLevel = "7+ yrs";
            } else if (tLow2.contains("senior") || tLow2.contains("sr.") || tLow2.contains("sr ") || tLow2.contains("lead")) {
                l.minYoe = 5; l.maxYoe = 8; l.expLevel = "5–8 yrs";
            } else if ("gig".equals(l.type)) {
                l.minYoe = 3; l.maxYoe = 5;
            }
        }

        // 9. Strict USD-only currency check (drop EUR, GBP, CAD, AUD, INR, CHF, etc.)
        if (!l.nonUsdCurrency) {
            l.nonUsdCurrency = hasNonUsdCurrency(l);
        }

        // 10. Role Track (Core SWE vs Security/Hardware/QA/ERP/Weird) + Just Posted + Real Talk
        boolean isExcl = RX_EXCL_TRACK.matcher(tLow2).find();
        if ("bounty".equals(l.type) || "oss".equals(l.type)) l.roleTrack = "bounty";
        else if (isExcl) l.roleTrack = "excluded";
        else if (RX_TRK_AI.matcher(tLow2).find()) l.roleTrack = "ai";
        else if (RX_TRK_FULL.matcher(tLow2).find()) l.roleTrack = "fullstack";
        else if (RX_TRK_FE.matcher(tLow2).find()) l.roleTrack = "frontend";
        else l.roleTrack = "core";
        long nowMs = System.currentTimeMillis();
        l.isJustPosted = (l.postedAt > 0 && (nowMs - l.postedAt) <= 24L * 3600000L)
            || (l.firstSeenAt > 0 && (nowMs - l.firstSeenAt) <= 6L * 3600000L);

        if (empty(l.realTalk)) l.realTalk = extractRealTalk(l.description);
        List<String> flags = new ArrayList<>();
        if (RX_FLAG_5D.matcher(low).find()) flags.add("5x/wk On-site");
        if (RX_FLAG_ONCALL.matcher(low).find()) flags.add("On-call");
        if (RX_FLAG_CLEARANCE.matcher(low).find()) flags.add("Clearance req.");
        if (RX_FLAG_TRAVEL.matcher(low).find()) flags.add("Travel req.");
        if (l.postedAt > 0 && (System.currentTimeMillis() - l.postedAt) >= 60L * 86400000L) flags.add("Stale 60d+");
        l.redFlags = join(flags, " · ");

        List<String> highs = new ArrayList<>();
        if (l.postedAt > 0 && (System.currentTimeMillis() - l.postedAt) <= 2L * 86400000L) highs.add("Fresh ≤48h");
        if (l.baseMid >= 230000) highs.add("Top 10% Base");
        else if (l.baseMid >= 200000) highs.add("$200k+ Base");
        if (l.isRemote && l.baseMid >= 180000) highs.add("High-Pay Remote");
        if (!empty(l.equityInfo) && (!empty(l.annualBonus) || !empty(l.signOnBonus))) highs.add("Equity + Bonus");
        l.highlights = join(highs, " · ");
    }

    private String extractRealTalk(String desc) {
        if (empty(desc)) return "";
        String[] lines = desc.replace("\r\n", "\n").split("\n+");
        Pattern roleActionRx = RX_ROLE_ACTION;
        Pattern marketingFluffRx = RX_MARKETING_FLUFF;
        StringBuilder sb = new StringBuilder();
        int count = 0;
        for (String rawLn : lines) {
            String ln = rawLn.replaceAll("^[•\\-*▪–—\\s]+", "").replaceAll("\\s+", " ").trim();
            if (ln.length() < 35 || ln.length() > 340) continue;
            if (marketingFluffRx.matcher(ln).find()) continue;
            if (RX_RT_LEGAL.matcher(ln).find()) continue;
            if (roleActionRx.matcher(ln).find()) {
                if (sb.length() > 0 && sb.length() + ln.length() > 480) break;
                if (sb.length() > 0) sb.append(" ");
                sb.append(ln.replaceAll("[.!?]+$", "")).append(".");
                count++;
                if (count >= 3) break;
            }
        }
        return sb.toString();
    }

    private void parseBaseRange(Lead l) {
        l.payMin = 0; l.payMax = 0; l.baseMid = 0;
        String pt = l.payText == null ? "" : l.payText;
        String low = pt.toLowerCase(Locale.US);
        boolean hourly = low.contains("/hr") || low.contains("per hour") || low.contains("/hour");
        boolean monthly = low.contains("/mo") || low.contains("per month") || low.contains("/month");
        if (!empty(pt) && !low.contains("prize")) {
            Matcher m = RX_MONEY_TOKEN.matcher(pt.replace(",", ""));
            List<Integer> vals = new ArrayList<>();
            while (m.find()) {
                int v = parseScaledMoney(m.group(1), m.group(2));
                if (hourly) v *= 2000;
                else if (monthly) v *= 12;
                if (v >= 45000 && v <= 650000) vals.add(v);
            }
            if (vals.size() >= 2) {
                l.payMin = Math.min(vals.get(0), vals.get(1));
                l.payMax = Math.max(vals.get(0), vals.get(1));
                l.baseMid = (l.payMin + l.payMax) / 2;
            } else if (vals.size() == 1) {
                l.payMin = vals.get(0); l.payMax = vals.get(0); l.baseMid = vals.get(0);
            }
        }
        if (l.baseMid == 0 && l.payAmount >= 45000 && l.payAmount <= 650000) {
            l.payMin = l.payAmount; l.payMax = l.payAmount; l.baseMid = l.payAmount;
        }
    }

    private int parseScaledMoney(String num, String suffix) {
        try {
            double v = Double.parseDouble(num.replace(",", ""));
            if ("k".equalsIgnoreCase(suffix)) v *= 1000.0;
            else if ("m".equalsIgnoreCase(suffix)) v *= 1000000.0;
            return (int) Math.round(v);
        } catch (Exception e) { return 0; }
    }

    private String fmtK(int amount) {
        if (amount >= 1000) return Math.round(amount / 1000.0) + "k";
        return String.valueOf(amount);
    }

    private int userYoe() {
        return Math.max(0, CURRENT_YEAR - userStartYear);
    }

    /** Bucket index: 0 = 0-2y, 1 = 3-5y (You: 5y), 2 = 6-8y, 3 = 9+y. */
    private int yoeBucket(Lead l) {
        int y = l.minYoe >= 0 ? l.minYoe : 3;
        if (y <= 2) return 0;
        if (y <= 5) return 1;
        if (y <= 8) return 2;
        return 3;
    }

    private int yoeBucketForYears(int years) {
        if (years <= 2) return 0;
        if (years <= 5) return 1;
        if (years <= 8) return 2;
        return 3;
    }

    /** 2026 US SWE baseline medians by YoE bucket (used when live sample < 5 roles). */
    private int calibratedMedianBase(int bucket) {
        switch (bucket) {
            case 0: return 130000;
            case 1: return 175000; // 3-5 YoE (5 yrs SWE since 2021)
            case 2: return 205000;
            default: return 235000;
        }
    }

    private int calibratedMedianTc(int bucket) {
        switch (bucket) {
            case 0: return 165000;
            case 1: return 235000; // 3-5 YoE
            case 2: return 295000;
            default: return 370000;
        }
    }

    private String yoeBucketLabel(int bucket) {
        switch (bucket) {
            case 0: return "0–2 yrs";
            case 1: return "3–5 yrs";
            case 2: return "6–8 yrs";
            default: return "9+ yrs";
        }
    }

    private int[] liveBaseQuartilesForBucket(int bucket) {
        if (bucket < 0 || bucket > 3) bucket = 1;
        if (benchmarksDirty || cachedQuartiles[bucket] == null) {
            List<Integer> vals = new ArrayList<>();
            for (Lead x : allLeads) {
                if (x.junk || x.irrelevantRole || x.nonUsdCurrency || x.baseMid < 45000) continue;
                if (yoeBucket(x) == bucket) vals.add(x.baseMid);
            }
            if (vals.size() < 5) {
                int m = calibratedMedianBase(bucket);
                cachedQuartiles[bucket] = new int[]{Math.round(m * 0.85f), m, Math.round(m * 1.18f), vals.size()};
            } else {
                Collections.sort(vals);
                int p25 = vals.get(vals.size() / 4);
                int p50 = vals.get(vals.size() / 2);
                int p75 = vals.get((vals.size() * 3) / 4);
                cachedQuartiles[bucket] = new int[]{p25, p50, p75, vals.size()};
            }
        }
        return cachedQuartiles[bucket];
    }

    private int liveMedianBaseForBucket(int bucket) {
        return liveBaseQuartilesForBucket(bucket)[1];
    }

    /** Compute TC median ONLY across roles that actually report equity or bonus (so base-only roles don't drag TC down!). */
    private int liveMedianTcForBucket(int bucket) {
        int baseMed = liveMedianBaseForBucket(bucket);
        List<Integer> lifts = new ArrayList<>();
        List<Integer> tcVals = new ArrayList<>();
        for (Lead x : allLeads) {
            if (x.junk || x.irrelevantRole || x.nonUsdCurrency || x.baseMid < 45000) continue;
            if (yoeBucket(x) != bucket) continue;
            int tc = x.totalCompEst >= x.baseMid ? x.totalCompEst : x.baseMid;
            tcVals.add(tc);
            if (x.totalCompEst > x.baseMid) lifts.add(x.totalCompEst - x.baseMid);
        }
        if (tcVals.size() < 5) return Math.max(baseMed, calibratedMedianTc(bucket));
        Collections.sort(tcVals);
        int cohortTc = tcVals.get(tcVals.size() / 2);
        if (lifts.size() >= 5) {
            Collections.sort(lifts);
            int liftTc = baseMed + lifts.get(lifts.size() / 2);
            return Math.max(baseMed, Math.max(cohortTc, liftTc));
        }
        return Math.max(baseMed, cohortTc);
    }

    private int liveTcSampleCountForBucket(int bucket) {
        int n = 0;
        for (Lead x : allLeads) {
            if (x.junk || x.irrelevantRole || x.nonUsdCurrency) continue;
            if (x.baseMid >= 40000 && x.totalCompEst > x.baseMid && yoeBucket(x) == bucket) n++;
        }
        return n;
    }

    private int liveBasePercentile(int baseMid) {
        if (baseMid < 40000) return -1;
        int total = 0, below = 0;
        for (Lead x : allLeads) {
            if (x.junk || x.irrelevantRole || x.nonUsdCurrency || x.baseMid < 40000) continue;
            total++;
            if (x.baseMid <= baseMid) below++;
        }
        if (total < 5) return -1;
        return Math.max(1, Math.min(99, (below * 100) / total));
    }

    private String yoeFitSummary(Lead l) {
        int u = userYoe();
        if (l.minYoe <= 0 && l.maxYoe <= 0) return "Not specified · You have " + u + " yrs (since " + userStartYear + ")";
        if (l.minYoe <= 0 && l.maxYoe > 0) return "Up to " + l.maxYoe + " yrs · You have " + u + " yrs";
        if (u >= l.minYoe && u <= Math.max(l.maxYoe, l.minYoe + 2)) {
            return "Strong fit · Asks " + l.minYoe + "–" + Math.max(l.maxYoe, l.minYoe + 2) + " yrs (You: " + u + " yrs)";
        }
        if (u < l.minYoe) {
            int gap = l.minYoe - u;
            return (gap <= 2 ? "Slight stretch" : "Stretch role") + " · Asks " + l.minYoe + "+ yrs (You: " + u + " yrs)";
        }
        String ask = l.maxYoe > l.minYoe ? (l.minYoe + "–" + l.maxYoe + " yrs") : (l.minYoe + "+ yrs");
        return "Overqualified · Asks " + ask + " (You: " + u + " yrs)";
    }

    private boolean hasNonUsdCurrency(Lead l) {
        String pay = l.payText == null ? "" : l.payText;
        String title = l.title == null ? "" : l.title;
        String check = (pay + " " + title).trim();
        if (check.isEmpty()) return false;
        boolean hasUsd = RX_USD_CODE.matcher(check).find();
        boolean hasForeign = RX_FOREIGN_CUR.matcher(check).find();
        if (hasForeign && !hasUsd) return true;
        // Also check payText alone if it contains a foreign symbol
        if (!pay.isEmpty() && (pay.contains("€") || pay.contains("£") || pay.contains("₹") || pay.contains("¥"))) {
            return true;
        }
        return false;
    }

    private boolean hasBonusOrEquity(Lead l) {
        return l.equityEst > 0 || l.bonusEst > 0 || !empty(l.annualBonus) || !empty(l.signOnBonus) || !empty(l.equityInfo);
    }

    /** Reject things that aren't actual opportunities: showcases, discussions, articles. */
    private boolean isJunk(Lead l) {
        String t = (l.title == null ? "" : l.title).toLowerCase(Locale.US);
        if (t.length() < 4) return true;
        String[] bad = {
            "show hn", "tell hn", "launch hn", "ask hn", "[d]", "[discussion]", "[p]", "[n]",
            "megathread", "weekly thread", "monthly thread", "daily thread", "psa:", "psa ",
            "i built", "i made", "i created", "i've built", "i wrote", "we built", "we made",
            "how to ", "how i ", "tutorial", "rant", "thoughts?", "what's your", "whats your",
            "anyone else", "is it just me"
        };
        for (String b : bad) if (t.contains(b)) return true;
        return false;
    }

    private String idOf(Lead l) {
        String normU = normalizeSyncUrl(l.url);
        String basis = l.source + "" + normKey(l.title) + "" + (empty(normU) ? l.url : normU);
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] h = md.digest(basis.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(Character.forDigit((b >> 4) & 0xF, 16))
                                .append(Character.forDigit(b & 0xF, 16));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(basis.hashCode());
        }
    }

    private String normKey(String s) {
        if (s == null) return "";
        return s.toLowerCase(Locale.US).replaceAll("[^a-z0-9]+", " ").trim();
    }

    private String httpGet(String spec) throws Exception {
        return httpGet(spec, 3 * 1024 * 1024);
    }

    private String httpGet(String spec, int maxChars) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(spec).openConnection();
        try {
            c.setConnectTimeout(12000);
            c.setReadTimeout(18000);
            c.setInstanceFollowRedirects(true);
            c.setRequestProperty("User-Agent", "OpportunityRadar/2.0 (Android; research)");
            c.setRequestProperty("Accept", "application/json,text/plain,text/xml,application/rss+xml,*/*");
            int code = c.getResponseCode();
            InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
            if (in == null) {
                if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
                return "";
            }
            StringBuilder b = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                char[] buf = new char[8192];
                int n;
                while ((n = r.read(buf)) > 0) {
                    b.append(buf, 0, n);
                    if (b.length() >= maxChars) break;
                }
            }
            if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
            return b.toString();
        } finally {
            c.disconnect();
        }
    }

    // ------------------------------------------------ salary enrichment ----

    private static final class EnrichPatch {
        final Lead lead;
        long postedAt;
        String date;
        String payText;
        int payAmount;
        EnrichPatch(Lead lead) { this.lead = lead; }
    }

    // --------------------------------------------------------- ranking ----

    private void rescoreAndRender() {
        benchmarksDirty = true;
        for (int i = 0; i < 4; i++) cachedQuartiles[i] = null;
        List<String> skills = skills();
        // Implicit Taste Engine: learn weights from saved (+) and hidden (-) roles
        Map<String, Float> coW = new java.util.HashMap<>();
        Map<String, Float> skW = new java.util.HashMap<>();
        int tasteCount = 0;
        for (Lead l : allLeads) {
            boolean isSav = saved.contains(l.id);
            boolean isHid = hidden.contains(l.id);
            if (!isSav && !isHid) continue;
            tasteCount++;
            float w = isSav ? 1f : -1f;
            if (!empty(l.company)) {
                String ck = l.company.toLowerCase(Locale.US);
                coW.put(ck, (coW.containsKey(ck) ? coW.get(ck) : 0f) + w * 3.5f);
            }
            if (!empty(l.techStack)) {
                for (String tk : l.techStack.split(" · ")) {
                    String s = tk.trim();
                    if (!s.isEmpty()) skW.put(s, (skW.containsKey(s) ? skW.get(s) : 0f) + w * 2.5f);
                }
            }
        }
        for (Lead l : allLeads) {
            score(l, skills);
            int delta = 0;
            if (tasteCount > 0) {
                float d = 0f;
                if (!empty(l.company)) {
                    Float cv = coW.get(l.company.toLowerCase(Locale.US));
                    if (cv != null) d += cv;
                }
                if (!empty(l.techStack)) {
                    for (String tk : l.techStack.split(" · ")) {
                        Float sv = skW.get(tk.trim());
                        if (sv != null) d += sv;
                    }
                }
                delta = Math.max(-15, Math.min(18, Math.round(d)));
            }
            l.tasteDelta = delta;
            l.score = Math.max(15, Math.min(99, l.score + delta));
        }
        final boolean byScore = "score".equals(sort);
        final boolean byPay = "pay".equals(sort);
        Collections.sort(allLeads, new Comparator<Lead>() {
            public int compare(Lead a, Lead b) {
                if (byPay) {
                    boolean pa = hasPay(a), pb = hasPay(b);
                    if (pa != pb) return pa ? -1 : 1;
                    if (a.payAmount != b.payAmount) return Integer.compare(b.payAmount, a.payAmount);
                    return Integer.compare(b.score, a.score);
                }
                if (byScore) {
                    if (a.score != b.score) return Integer.compare(b.score, a.score);
                    return Long.compare(dayBucket(b.postedAt), dayBucket(a.postedAt));
                }
                long da = dayBucket(a.postedAt), db = dayBucket(b.postedAt);
                if (da != db) return Long.compare(db, da);
                boolean pa = hasPay(a), pb = hasPay(b);
                if (pa != pb) return pa ? -1 : 1;
                if (a.payAmount != b.payAmount) return Integer.compare(b.payAmount, a.payAmount);
                return Integer.compare(b.score, a.score);
            }
        });
        rebuildCategoryChips();
        render();
        if ("saved".equals(activeTab)) renderSavedTab();
    }

    private long dayBucket(long t) {
        if (t <= 0) return 0;
        return t / (24L * 60L * 60L * 1000L);
    }

    /** Calibrated match score (20–96 spread so scores actually differentiate opportunities). */
    private void score(Lead l, List<String> skills) {
        if (l.scoreHay == null) {
            l.scoreHay = ((l.title == null ? "" : l.title) + " " + (l.company == null ? "" : l.company) + " " + (l.techStack == null ? "" : l.techStack) + " " + (l.meta == null ? "" : l.meta)).toLowerCase(Locale.US);
        }
        String hay = l.scoreHay;
        int score = 26;
        List<String> reasons = new ArrayList<>();
        int matches = 0;
        for (String s : skills) {
            if (s.length() > 1 && hay.contains(s)) {
                matches++;
                if (matches <= 4) reasons.add(s);
            }
        }
        // Up to +36 from skill overlap (6 pts each, max 6 skills)
        score += Math.min(36, matches * 6);
        if (l.payAmount >= 150000) score += 12;
        else if (l.payAmount >= 90000) score += 8;
        else if (hasPay(l)) score += 4;
        if (hasBonusOrEquity(l)) score += 6;
        if (l.usExplicit) score += 4;
        int fresh = freshness(l.postedAt);
        score += Math.min(10, fresh / 2);
        // Down-rank stale/ghost reqs open 60+ days
        if (l.postedAt > 0 && (System.currentTimeMillis() - l.postedAt) >= 60L * 24L * 60L * 60L * 1000L) {
            score -= 10;
        }
        // Align scoring with user's 5 YoE SWE profile (don't penalize Senior roles!)
        int u = userYoe();
        if (l.minYoe >= 0 && u >= l.minYoe && u <= Math.max(l.maxYoe, l.minYoe + 2)) score += 6;
        else if (l.minYoe >= u + 4) score -= 6;
        if (l.irrelevantRole) score -= 35;
        // Strong freshness weighting so fresh roles (<72h) beat stale 1-month-old roles!
        if (l.postedAt > 0) {
            long ageH = Math.max(0L, (System.currentTimeMillis() - l.postedAt) / 3600000L);
            if (ageH <= 24) score += 16;
            else if (ageH <= 72) score += 11;
            else if (ageH <= 168) score += 6;
            else if (ageH >= 600) score -= 12;
            else if (ageH >= 336) score -= 6;
        }
        // Tier-1 Big Tech / Frontier AI prestige boost (especially for APIs like Netflix/Amazon/Nvidia without inline salary ranges)
        String coLow = (l.company == null ? "" : l.company).toLowerCase(Locale.US);
        if (coLow.contains("netflix") || coLow.contains("meta") || coLow.contains("amazon") || coLow.contains("nvidia")
                || coLow.contains("google") || coLow.contains("apple") || coLow.contains("openai")
                || coLow.contains("anthropic") || coLow.contains("stripe") || coLow.contains("databricks")) {
            score += 12;
        }
        // Soft-deprioritize already viewed jobs so fresh unseen leads always surface first
        if (seen.contains(l.id)) score -= 18;
        // Deterministic scoring: never randomly shuffle rows
        l.score = Math.max(15, Math.min(99, score));
        l.reason = join(reasons, " / ");
    }

    // ---------------------------------------------------------- render ----

    private void renderWithFlip(long durationMs) {
        if (feedListView == null) { render(); return; }
        java.util.Map<String, android.graphics.Rect> first = FlipAnimator.captureKeyedBounds(feedListView);
        render();
        FlipAnimator.playKeyedFlip(feedListView, first, durationMs);
    }

    private void render() {
        if (feedListView == null || feedAdapter == null) return;
        renderedLeads.clear();
        renderedItems.clear();
        String qLower = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.US);
        List<Lead> matched = new ArrayList<>();
        for (Lead l : allLeads) {
            if (matchesCurrentFeed(l)) matched.add(l);
        }

        // Apply user's active Sort By (Top Match / Newest / Highest Base / Highest Est. TC / Company A-Z)
        Collections.sort(matched, new Comparator<Lead>() {
            public int compare(Lead a, Lead b) {
                if ("recent".equals(sort)) {
                    int c = Long.compare(b.postedAt, a.postedAt);
                    return c != 0 ? c : Integer.compare(b.score, a.score);
                }
                if ("pay".equals(sort)) {
                    int pa = a.baseMid > 0 ? a.baseMid : a.payAmount;
                    int pb = b.baseMid > 0 ? b.baseMid : b.payAmount;
                    int c = Integer.compare(pb, pa);
                    return c != 0 ? c : Integer.compare(b.score, a.score);
                }
                if ("tc".equals(sort)) {
                    int ta = a.totalCompEst > 0 ? a.totalCompEst : Math.max(a.baseMid, a.payAmount);
                    int tb = b.totalCompEst > 0 ? b.totalCompEst : Math.max(b.baseMid, b.payAmount);
                    int c = Integer.compare(tb, ta);
                    return c != 0 ? c : Integer.compare(b.score, a.score);
                }
                if ("company".equals(sort)) {
                    String ca = empty(a.company) ? "" : a.company;
                    String cb = empty(b.company) ? "" : b.company;
                    int c = ca.compareToIgnoreCase(cb);
                    return c != 0 ? c : Integer.compare(b.score, a.score);
                }
                int c = Integer.compare(b.score, a.score);
                return c != 0 ? c : Long.compare(b.postedAt, a.postedAt);
            }
        });

        // Round-robin company diversity in Top Match mode; preserve strict order for Pay/TC/Newest/Company sorts!
        List<Lead> diverse = new ArrayList<>(matched.size());
        if (qLower.isEmpty() && ("match".equals(sort) || "score".equals(sort) || empty(sort)) && matched.size() > 3) {
            LinkedHashMap<String, List<Lead>> byCo = new LinkedHashMap<>();
            Set<String> seenCoTitle = new HashSet<>();
            List<Lead> dupTitleTail = new ArrayList<>();
            for (Lead l : matched) {
                String k = (empty(l.company) ? (l.source == null ? "other" : l.source) : l.company).trim().toLowerCase(Locale.US);
                String ctKey = k + "|" + normKey(l.title);
                if (!seenCoTitle.add(ctKey)) {
                    dupTitleTail.add(l);
                    continue;
                }
                List<Lead> q = byCo.get(k);
                if (q == null) { q = new ArrayList<>(); byCo.put(k, q); }
                q.add(l);
            }
            int passIdx = 0;
            boolean added = true;
            while (added && diverse.size() < 60000) {
                added = false;
                for (List<Lead> q : byCo.values()) {
                    if (passIdx < q.size()) {
                        diverse.add(q.get(passIdx));
                        added = true;
                    }
                }
                passIdx++;
            }
            diverse.addAll(dupTitleTail);
        } else {
            diverse.addAll(matched);
        }

        renderedLeads.addAll(diverse);
        if (groupByCompany) {
            LinkedHashMap<String, List<Lead>> grp = new LinkedHashMap<>();
            for (Lead l : diverse) {
                String cn = empty(l.company) ? (empty(l.source) ? "Other" : l.source) : l.company.trim();
                String ck = cn.toLowerCase(Locale.US);
                List<Lead> gl = grp.get(ck);
                if (gl == null) { gl = new ArrayList<>(); grp.put(ck, gl); }
                gl.add(l);
            }
            for (Map.Entry<String, List<Lead>> e : grp.entrySet()) {
                List<Lead> gl = e.getValue();
                if (gl.size() == 1) {
                    FeedItem fi = new FeedItem();
                    fi.lead = gl.get(0);
                    renderedItems.add(fi);
                } else {
                    FeedItem hdr = new FeedItem();
                    hdr.isGroup = true;
                    hdr.coKey = e.getKey();
                    hdr.coName = empty(gl.get(0).company) ? gl.get(0).source : gl.get(0).company.trim();
                    hdr.count = gl.size();
                    int mxB = 0;
                    for (Lead glItem : gl) {
                        int b = glItem.baseMid > 0 ? glItem.baseMid : glItem.payAmount;
                        if (b > mxB) mxB = b;
                    }
                    hdr.maxBase = mxB;
                    renderedItems.add(hdr);
                    if (expandedCompanies.contains(hdr.coKey)) {
                        for (Lead glItem : gl) {
                            FeedItem child = new FeedItem();
                            child.lead = glItem;
                            child.isChild = true;
                            renderedItems.add(child);
                        }
                    }
                }
            }
        } else {
            for (Lead l : diverse) {
                FeedItem fi = new FeedItem();
                fi.lead = l;
                renderedItems.add(fi);
            }
        }
        feedAdapter.clearCache();
        feedAdapter.notifyDataSetChanged();
        Set<String> uniqCos = new HashSet<>();
        for (Lead l : matched) uniqCos.add((empty(l.company) ? l.source : l.company).toLowerCase(Locale.US));
        String countSummary = matched.size() + " roles · " + uniqCos.size() + " companies";
        if (feedCountLabel != null) feedCountLabel.setText(loading && matched.isEmpty() ? "Scanning live boards…" : countSummary);
        if (feedSortLabel != null) feedSortLabel.setText("Sort: " + sortDisplayName() + " ⌄");
        if (status != null && !loading) status.setText(countSummary);
    }

    private String sortDisplayName() {
        if ("recent".equals(sort)) return "Newest";
        if ("pay".equals(sort)) return "Highest Base";
        if ("tc".equals(sort)) return "Highest TC";
        if ("company".equals(sort)) return "Company A–Z";
        return "Top Match";
    }

    private boolean matchesSearch(Lead l, String qLower) {
        String hay = (l.title + " " + l.company + " " + l.source + " " + l.meta + " " + l.reason
            + " " + l.payText + " " + l.description).toLowerCase(Locale.US);
        for (String tok : qLower.split("\\s+")) {
            if (!tok.isEmpty() && !hay.contains(tok)) return false;
        }
        return true;
    }

    private CharSequence highlightQuery(String text) {
        if (empty(text) || empty(searchQuery)) return text == null ? "" : text;
        SpannableString sp = new SpannableString(text);
        String lower = text.toLowerCase(Locale.US);
        for (String tok : searchQuery.toLowerCase(Locale.US).split("\\s+")) {
            if (tok.isEmpty()) continue;
            int idx = lower.indexOf(tok);
            while (idx >= 0) {
                sp.setSpan(new ForegroundColorSpan(CYAN), idx, idx + tok.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new StyleSpan(Typeface.BOLD), idx, idx + tok.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                idx = lower.indexOf(tok, idx + tok.length());
            }
        }
        return sp;
    }

    private void appendSpan(android.text.SpannableStringBuilder sb, String s, int color, boolean bold) {
        int start = sb.length();
        sb.append(s);
        sb.setSpan(new ForegroundColorSpan(color), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bold) sb.setSpan(new StyleSpan(Typeface.BOLD), start, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    /** Editorial zero-border hairline-separated opportunity row with Swipe-Right Save & Swipe-Left Hide. */
    private View card(final Lead l, final boolean inSavedTab) {
        final boolean isSaved = saved.contains(l.id);
        final FrameLayout outer = new FrameLayout(this);
        outer.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        outer.setTag(l);
        FlipAnimator.setKey(outer, "lead:" + l.id);

        // Swipe reveal (transparent until dragged — no boxy card!)
        final FrameLayout swipeBg = new FrameLayout(this);
        final GradientDrawable swipeBgDrawable = panel(0x00000000, 0x00000000, dp(24), 0);
        swipeBg.setBackground(swipeBgDrawable);
        swipeBg.setVisibility(View.INVISIBLE);
        final TextView leftLbl = text(isSaved ? "Unsave" : "Save", 13.5f, lightMode ? EMERALD : 0xFFE8C99B, true);
        leftLbl.setGravity(Gravity.CENTER_VERTICAL);
        leftLbl.setPadding(dp(20), 0, 0, 0);
        swipeBg.addView(leftLbl, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.LEFT));
        final TextView rightLbl = text("Pass", 13.5f, CORAL, true);
        rightLbl.setGravity(Gravity.CENTER_VERTICAL);
        rightLbl.setPadding(0, 0, dp(20), 0);
        swipeBg.addView(rightLbl, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT, Gravity.RIGHT));
        outer.addView(swipeBg, matchFrame());

        // Frameless editorial row floating directly over the Global Illumination light field (ZERO rectangle box!)
        final LinearLayout fg = new LinearLayout(this);
        fg.setOrientation(LinearLayout.VERTICAL);
        fg.setBackgroundColor(Color.TRANSPARENT);
        fg.setPadding(0, dp(18), 0, 0);
        outer.addView(fg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Row 1: Logo + Company + Location/Age + Subtle Right Match
        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        String coName = empty(l.company) ? (l.source == null ? "" : l.source) : l.company;
        View logo = companyLogoView(coName, 22);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(22), dp(22));
        llp.rightMargin = dp(10);
        topRow.addView(logo, llp);

        List<String> metaBits = new ArrayList<>();
        if (!empty(coName)) metaBits.add(coName);
        if (l.isRemote) metaBits.add("Remote");
        else if (l.usExplicit) metaBits.add("US");
        String ageStr = postedLabel(l.postedAt);
        if (!empty(ageStr)) metaBits.add(ageStr);
        TextView coV = text(join(metaBits, " · "), 12.5f, MUTED, false);
        coV.setMaxLines(1);
        coV.setEllipsize(android.text.TextUtils.TruncateAt.END);
        topRow.addView(coV, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String st = stageOf(l.id);
        boolean showStageTag = !empty(st) && !(inSavedTab && "saved".equals(st));
        TextView rightTag = text(showStageTag ? st.toUpperCase(Locale.US) : (l.score + "%"),
            12, showStageTag ? (lightMode ? INK : 0xFFE8C99B) : (l.score >= 85 ? INK : FAINT), showStageTag || l.score >= 85);
        LinearLayout.LayoutParams rtp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rtp.leftMargin = dp(10);
        topRow.addView(rightTag, rtp);
        fg.addView(topRow);

        // Row 2: Large Editorial Title (no box, pure typography)
        TextView ti = text(cleanDisplayTitle(l), 17.5f, INK, true);
        ti.setMaxLines(2);
        ti.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ti.setLetterSpacing(-0.025f);
        ti.setLineSpacing(dp(2.5f), 1.0f);
        LinearLayout.LayoutParams tiLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tiLp.topMargin = dp(7);
        fg.addView(ti, tiLp);

        // Row 3: Warm Champagne Comp + Quiet Stack
        LinearLayout botRow = new LinearLayout(this);
        botRow.setOrientation(LinearLayout.HORIZONTAL);
        botRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams brLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        brLp.topMargin = dp(7);

        String payStr = displayPay(l);
        if (!empty(payStr)) {
            TextView pv = text(payStr, 14.5f, lightMode ? INK : 0xFFE8C99B, true);
            botRow.addView(pv);
            if (l.totalCompEst > l.baseMid && l.totalCompEst >= 60000) {
                botRow.addView(text("  ·  ~$" + fmtK(l.totalCompEst) + " TC", 12.5f, MUTED, false));
            }
        }
        if (!empty(l.techStack)) {
            String[] toks = l.techStack.split(" · ");
            String shortStk = toks.length >= 2 ? (toks[0] + " · " + toks[1]) : toks[0];
            TextView stkR = text(shortStk, 12, FAINT, false);
            if (!empty(payStr)) stkR.setGravity(Gravity.END);
            stkR.setMaxLines(1);
            stkR.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams skLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (!empty(payStr)) skLp.leftMargin = dp(10);
            botRow.addView(stkR, skLp);
        }
        if (botRow.getChildCount() > 0) fg.addView(botRow, brLp);

        // Soft specular light-beam divider (fades at edges — never a rigid rectangle!)
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.8f)));
        dLp.topMargin = dp(18);
        fg.addView(lightBeamDivider(), dLp);

        // Smooth swipe-right Save / swipe-left Pass + tap to open Detail
        final float thresh = dp(84);
        fg.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY;
            boolean swiping, armed;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX(); downY = e.getRawY();
                        swiping = false; armed = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (!swiping && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.4f) {
                            swiping = true;
                            swipeBg.setVisibility(View.VISIBLE);
                            if (v.getParent() != null) v.getParent().requestDisallowInterceptTouchEvent(true);
                        }
                        if (swiping) {
                            float clamped = Math.max(-dp(120), Math.min(dp(120), dx));
                            fg.setTranslationX(clamped);
                            boolean isRight = clamped > 0;
                            leftLbl.setVisibility(isRight ? View.VISIBLE : View.INVISIBLE);
                            rightLbl.setVisibility(isRight ? View.INVISIBLE : View.VISIBLE);
                            swipeBgDrawable.setColor(Art.alpha(isRight ? (lightMode ? EMERALD : 0xFFE8C99B) : CORAL, Math.min(40, Math.round(Math.abs(clamped) * 0.35f))));
                            boolean nowArmed = Math.abs(clamped) >= thresh;
                            if (nowArmed != armed) { armed = nowArmed; haptics.swipeArm(v); }
                            return true;
                        }
                        return false;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        if (swiping) {
                            float tx = fg.getTranslationX();
                            boolean fire = e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(tx) >= thresh;
                            RadarSpring.springTranslate(fg, 0f, 0f, 620f, 34f);
                            swipeBg.setVisibility(View.INVISIBLE);
                            if (fire) {
                                if (tx > 0) toggleSavedWithFeedback(l);
                                else hideLeadWithUndo(l, v);
                            }
                            return true;
                        }
                        if (e.getActionMasked() == MotionEvent.ACTION_UP && Math.abs(e.getRawX() - downX) < touchSlop) {
                            tap(v);
                            hasSourceRect = v.getGlobalVisibleRect(lastSourceRect);
                                openDetail(l);
                        }
                        return true;
                }
                return false;
            }
        });
        return outer;
    }

    private void toggleSavedWithFeedback(final Lead l) {
        final boolean was = saved.contains(l.id);
        if (was) {
            saved.remove(l.id);
            leadStage.remove(l.id);
            saveLeadStages();
        } else {
            saved.add(l.id);
        }
        prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
        syncWithWebAsync();
        haptics.saveChime(rootShell, !was);
        updateBottomNavVisuals();
        rescoreAndRender();
        showUndo((was ? "Removed " : "Saved ") + shortTitle(l.title), new Runnable() {
            public void run() {
                if (was) saved.add(l.id); else saved.remove(l.id);
                prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
                updateBottomNavVisuals();
                rescoreAndRender();
            }
        });
    }

    private void hideLeadWithUndo(final Lead l, final View cardWrap) {
        hidden.add(l.id);
        capAndSave("hidden", hidden, 8000);
        syncWithWebAsync();
        cardWrap.animate().alpha(0f).translationX(-dp(220)).setDuration(170)
            .withEndAction(new Runnable() {
                public void run() {
                    cardWrap.setAlpha(1f);
                    cardWrap.setTranslationX(0f);
                    rebuildCategoryChips();
                    renderWithFlip(250L);
                    if ("saved".equals(activeTab)) renderSavedTab(false);
                }
            }).start();
        showUndo("Hidden " + shortTitle(l.title), new Runnable() {
            public void run() {
                hidden.remove(l.id);
                capAndSave("hidden", hidden, 8000);
                rebuildCategoryChips();
                renderWithFlip(250L);
                if ("saved".equals(activeTab)) renderSavedTab(false);
            }
        });
    }

    private String shortTitle(String t) {
        if (empty(t)) return "opportunity";
        return t.length() > 28 ? t.substring(0, 27) + "…" : t;
    }

    private void showUndo(String message, final Runnable undoAction) {
        if (undoHost == null) return;
        boolean inDetail = detailOverlay != null && detailOverlay.getVisibility() == View.VISIBLE;
        undoHost.setElevation(dp(inDetail ? 48 : 26));
        FrameLayout.LayoutParams ulp = (FrameLayout.LayoutParams) undoHost.getLayoutParams();
        int desiredBot = dp(inDetail ? 88 : 86) + insetBottom;
        if (ulp.bottomMargin != desiredBot) {
            ulp.bottomMargin = desiredBot;
            undoHost.setLayoutParams(ulp);
        }
        FlipAnimator.begin(undoHost, 220L);
        undoHost.removeAllViews();
        final LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(18), dp(11), dp(16), dp(11));
        bar.setBackground(new GlassSurfaceDrawable(lightMode, false, true, dp(14), densityF()));
        elevate(bar, 14);

        TextView msg = text(message, 13, INK, false);
        msg.setMaxLines(1);
        msg.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(msg, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (undoAction != null) {
            TextView btn = text("Undo", 13, ACCENT, true);
            btn.setPadding(dp(12), dp(4), dp(6), dp(4));
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    undoHost.removeAllViews();
                    undoAction.run();
                }
            });
            bar.addView(btn);
        }

        undoHost.addView(bar, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        bar.setTranslationY(dp(20));
        bar.setAlpha(0f);
        bar.animate().translationY(0f).alpha(1f).setDuration(180).start();
        bar.postDelayed(new Runnable() {
            public void run() {
                if (undoHost != null && undoHost.indexOfChild(bar) >= 0) {
                    bar.animate().alpha(0f).translationY(dp(16)).setDuration(160)
                        .withEndAction(new Runnable() {
                            public void run() { undoHost.removeView(bar); }
                        }).start();
                }
            }
        }, 3800);
    }

    private View reasonChips(String reason, int accent) {
        HorizontalScrollView sv = new HorizontalScrollView(this);
        sv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        sv.addView(row);
        String[] parts = reason.split("\\s*/\\s*");
        int n = 0;
        for (String p : parts) {
            p = p.trim();
            if (p.isEmpty() || n >= 4) continue;
            TextView chip = text(p, 10, 0xFFCFD8E6, true);
            chip.setSingleLine(true);
            chip.setPadding(dp(8), dp(2.5f), dp(8), dp(2.5f));
            chip.setBackground(panel(0x12FFFFFF, Art.alpha(accent, 0x38), dp(9), 1));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(5);
            row.addView(chip, lp);
            n++;
        }
        LinearLayout.LayoutParams svp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        svp.topMargin = dp(8);
        sv.setLayoutParams(svp);
        return sv;
    }

    // ------------------------------------------------------ seen logic ----

    private boolean isViewed(Lead l) {
        if (l == null) return false;
        if (seen.contains(l.id)) return true;
        String nu = normalizeSyncUrl(l.url);
        return !nu.isEmpty() && seenUrls.contains(nu);
    }

    private void markSeen(Lead l) {
        if (l == null) return;
        boolean changed = seen.add(l.id);
        String nu = normalizeSyncUrl(l.url);
        if (!nu.isEmpty() && seenUrls.add(nu)) changed = true;
        if (changed) {
            capAndSave("seen", seen, 5000);
            capAndSave("seenUrls", seenUrls, 5000);
            updateBottomNavVisuals();
            rebuildCategoryChips();
            render();
            if ("viewed".equals(activeTab)) renderViewedTab();
        }
    }

    // ---------------------------------------------------------- detail ----

    private void openDetail(Lead l) {
        markSeen(l);
        activeDetailLeadId = l.id;
        showDetail(l, true);
        String dCheck = l.description == null ? "" : l.description.trim();
        if ((dCheck.length() < 1800 || dCheck.endsWith("...") || dCheck.endsWith("…")) && !detailFetched.contains(l.id)) {        }
    }

    private void showDetail(final Lead l) { showDetail(l, true); }

    private View collapsibleDrawer(String title, final View content, boolean startOpen) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        View hr = new View(this);
        hr.setBackgroundColor(STROKE);
        wrap.addView(hr, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.6f))));

        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.setPadding(0, dp(15), 0, dp(15));
        TextView lbl = text(title, 15f, INK, true);
        hdr.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView chev = text("›", 19f, THEME_PRIMARY, false);
        chev.setRotation(startOpen ? 90f : 0f);
        hdr.addView(chev);
        wrap.addView(hdr);

        content.setVisibility(startOpen ? View.VISIBLE : View.GONE);
        wrap.addView(content);
        hdr.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                boolean open = content.getVisibility() != View.VISIBLE;
                ViewGroup animRoot = (wrap.getParent() instanceof ViewGroup && wrap.getParent().getParent() instanceof ViewGroup)
                    ? (ViewGroup) wrap.getParent().getParent()
                    : (wrap.getParent() instanceof ViewGroup ? (ViewGroup) wrap.getParent() : wrap);
                FlipAnimator.begin(animRoot, 260L);
                content.setVisibility(open ? View.VISIBLE : View.GONE);
                chev.animate().rotation(open ? 90f : 0f).setDuration(240L)
                    .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f)).start();
            }
        });
        return wrap;
    }

    private void showDetail(final Lead l, boolean animate) {
        if (detailOverlay == null) return;
        activeDetailLeadId = l.id;
        detailOverlay.removeAllViews();
        detailOverlay.setVisibility(View.VISIBLE);
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        detailOverlay.animate().cancel();
        detailOverlay.setTranslationY(0f);
        if (animate) {
            detailOverlay.setAlpha(0f);
            detailOverlay.animate().alpha(1f).setDuration(190).start();
        } else {
            detailOverlay.setAlpha(1f);
        }

        // Spatial Depth: blur & gently recede live feed behind full-bleed theme-matched glass sheet
        animateSpatialDepth(1f, 280L);
        detailOverlay.setBackgroundColor(sheetScrimColor());
        detailOverlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeDetail(); } });

        // Full-bleed edge-to-edge translucent glass canvas synced to active theme
        final float sheetRadius = dp(24);
        FrameLayout focusSheet = new FrameLayout(this);
        focusSheet.setClickable(true);
        focusSheet.setElevation(dp(24));
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        detailOverlay.addView(focusSheet, sheetLp);

        FrameLayout detailSceneRoot = new FrameLayout(this);
        detailSceneRoot.setPadding(insetLeft, insetTop, insetRight, insetBottom);
        focusSheet.addView(detailSceneRoot, matchFrame());

        GradientDrawable dGlass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fullSheetGlassColors());
        detailSceneRoot.setBackground(dGlass);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.TRANSPARENT);
        page.setPadding(0, dp(8), 0, 0);
        detailSceneRoot.addView(page, matchFrame());

        // Centered subtle Focus Sheet drag pill
        View pill = new View(this);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(99));
        pillBg.setColor(lightMode ? 0x33000000 : 0x38FFFFFF);
        pill.setBackground(pillBg);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(dp(38), dp(4));
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        pillLp.bottomMargin = dp(4);
        page.addView(pill, pillLp);

        // Full-bleed edge-to-edge Detail has no boxy frame border
        activeFocusSheet = focusSheet;
        if (animate) {
            if (glassSceneRoot != null) {
                glassSceneRoot.animate().cancel();
                glassSceneRoot.animate().translationX(-dp(24)).alpha(0.90f)
                    .setDuration(230L).setInterpolator(new DecelerateInterpolator()).start();
            }
            float wPx = getResources().getDisplayMetrics().widthPixels;
            focusSheet.setPivotX(wPx * 0.5f);
            focusSheet.setPivotY(getResources().getDisplayMetrics().heightPixels * 0.5f);
            focusSheet.setTranslationX(wPx * 0.14f);
            focusSheet.setTranslationY(0f);
            focusSheet.setScaleX(0.985f);
            focusSheet.setScaleY(0.985f);
            focusSheet.setAlpha(0f);
            focusSheet.post(new Runnable() {
                public void run() {
                    if (activeFocusSheet != focusSheet) return;
                    RadarSpring.springTranslate(focusSheet, 0f, 0f, 780f, 36f);
                    RadarSpring.springScale(focusSheet, 1f, 780f, 36f);
                    focusSheet.animate().alpha(1f).setDuration(200L)
                        .setInterpolator(new DecelerateInterpolator()).start();
                }
            });
        } else if (detailSlideDir != 0) {
            int sd = detailSlideDir;
            detailSlideDir = 0;
            FlipAnimator.directionalSlide(focusSheet, sd, dp(36), 220L);
        }

        // ---- 1. Clean Top Bar: Back | Levels.fyi | H-1B | Copy ----
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(18), dp(4), dp(18), dp(6));
        page.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(52)));

        FrameLayout back = new FrameLayout(this);
        back.setClickable(true);
        back.setBackground(framelessHover(8));
        back.addView(icon("back", INK, dp(18)), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        back.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(v); closeDetail(); } });
        bar.addView(back, new LinearLayout.LayoutParams(dp(38), dp(38)));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView moreOrb = text("•••", 13.5f, INK, true);
        moreOrb.setGravity(Gravity.CENTER);
        moreOrb.setBackground(framelessHover(8));
        attachPressSpring(moreOrb);
        moreOrb.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                final List<String> opts = new ArrayList<>();
                if (!empty(l.company)) { opts.add("Check Levels.fyi ↗"); opts.add("Check H-1B Salaries ↗"); }
                opts.add("Copy Job Link");
                showSpatialActionSheet(empty(l.company) ? "Actions" : l.company, opts.toArray(new String[0]), -1, new java.util.function.Consumer<Integer>() {
                    public void accept(Integer w) {
                        String pick = opts.get(w);
                        if (pick.contains("Levels.fyi")) openUrl(buildLevelsUrl(l.company));
                        else if (pick.contains("H-1B")) openUrl(buildH1bUrl(l.company));
                        else if (!empty(l.url)) {
                            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                            if (cm != null) { cm.setPrimaryClip(ClipData.newPlainText("opportunity", l.url)); showUndo("Link copied", null); }
                        }
                    }
                });
            }
        });
        bar.addView(moreOrb, new LinearLayout.LayoutParams(dp(38), dp(38)));

        // ---- 2. Scrollable Editorial Body ----
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setVerticalFadingEdgeEnabled(true);
        sv.setFadingEdgeLength(dp(22));
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22), dp(8), dp(22), dp(128) + insetBottom);
        sv.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        page.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        attachDetailGestures(focusSheet, sv, l);

        // Eyebrow + Logo
        String coWho = empty(l.company) ? l.source : l.company;
        LinearLayout coRow = new LinearLayout(this);
        coRow.setOrientation(LinearLayout.HORIZONTAL);
        coRow.setGravity(Gravity.CENTER_VERTICAL);
        View lg = companyLogoView(coWho, 38);
        LinearLayout.LayoutParams lgp = new LinearLayout.LayoutParams(dp(38), dp(38));
        lgp.rightMargin = dp(12);
        coRow.addView(lg, lgp);
        String age = postedLabel(l.postedAt);
        LinearLayout coMeta = new LinearLayout(this);
        coMeta.setOrientation(LinearLayout.VERTICAL);
        coMeta.addView(text(coWho, 14.5f, INK, true));
        String locSub = (!empty(l.meta) ? l.meta : "") + (!empty(age) ? ((!empty(l.meta) ? " · " : "") + age) : "");
        coMeta.addView(text(empty(locSub) ? "Live" : locSub, 12.5f, MUTED, false));
        coRow.addView(coMeta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(coRow);

        TextView titleV = text(cleanDisplayTitle(l), 26, INK, true);
        titleV.setLetterSpacing(-0.025f);
        titleV.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams tvp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tvp.topMargin = dp(10);
        body.addView(titleV, tvp);
        final TextView[] saveBtnRef = new TextView[1];
        final Runnable[] syncSaveAndStages = new Runnable[1];
        final long[] lastTitleTap = {0L};
        titleV.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                long now = android.os.SystemClock.uptimeMillis();
                if (now - lastTitleTap[0] < 320L) {
                    confirmTap(v);
                    toggleSavedWithFeedback(l);
                    if (syncSaveAndStages[0] != null) syncSaveAndStages[0].run();
                }
                lastTitleTap[0] = now;
            }
        });

        // Location is cleanly unified in the header line above

        // ---- 3. Unified 3-Metric Editorial Comp Strip (ZERO duplication!) ----
        int uYoe = userYoe();
        int uBucket = yoeBucketForYears(uYoe);
        int[] uQ = liveBaseQuartilesForBucket(uBucket);
        int uMedBase = uQ[1];
        // Glass metric card provides its own clean visual anchor (no extra hairline needed)

        if (hasPay(l)) {
            LinearLayout compLine = new LinearLayout(this);
            compLine.setOrientation(LinearLayout.HORIZONTAL);
            compLine.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = dp(12); clp.bottomMargin = dp(4);
            TextView bVal = text(displayPay(l), 20f, INK, true);
            bVal.setFontFeatureSettings("tnum");
            compLine.addView(bVal);
            if (l.totalCompEst > l.baseMid + 5000) {
                TextView tcV = text("  ·  ~$" + fmtK(l.totalCompEst) + " TC", 14.5f, MUTED, false);
                compLine.addView(tcV);
            }
            if (l.baseMid >= 45000 && uMedBase > 0) {
                int diff = Math.round(((l.baseMid - uMedBase) * 100f) / uMedBase);
                TextView dVal = text("  ·  " + (diff >= 0 ? "+" : "") + diff + "% vs " + uYoe + "y med", 13f, diff >= 5 ? EMERALD : (diff <= -10 ? CORAL : MUTED), true);
                compLine.addView(dVal);
            }
            body.addView(compLine, clp);
        } else {
            TextView unl = text("Salary unlisted · Check Levels.fyi ↗", 13f, MUTED, false);
            unl.setPadding(0, dp(10), 0, dp(4));
            unl.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(v); if (!empty(l.company)) openUrl(buildLevelsUrl(l.company)); } });
            body.addView(unl);
        }

        // Single whisper hairline before straight editorial description
        View topRule = new View(this);
        topRule.setBackgroundColor(lightMode ? 0x12000000 : 0x16FFFFFF);
        LinearLayout.LayoutParams trLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)));
        trLp.topMargin = dp(14); trLp.bottomMargin = dp(16);
        body.addView(topRule, trLp);

        // Straight into clean editorial job description (NO boxed widgets blocking the reading flow!)
        final LinearLayout descWrap = new LinearLayout(this);
        descWrap.setOrientation(LinearLayout.VERTICAL);
        descWrap.setPadding(0, 0, 0, dp(18));
        addFormattedDescription(descWrap, l.description);
        body.addView(descWrap);
        String rawD = l.description == null ? "" : l.description.trim();
        boolean looksTruncated = rawD.length() < 1800
            || (!rawD.endsWith(".") && !rawD.endsWith("!") && !rawD.endsWith("?") && !rawD.endsWith(")") && !rawD.endsWith("\""));
        if (!empty(l.url) && !l.fullDescFetched && looksTruncated) {
            fetchFullDescriptionAsync(l, descWrap);
        }

        // Signals & Red Flags (concise 1-line)
        if (!empty(l.highlights) || l.tasteDelta > 0) {
            String s = !empty(l.highlights) ? l.highlights : "";
            body.addView(text(s, 12, EMERALD, true));
        }
        if (!empty(l.redFlags)) {
            TextView rf = text(l.redFlags, 12, CORAL, true);
            LinearLayout.LayoutParams rfp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rfp.topMargin = dp(3);
            body.addView(rf, rfp);
        }

        // Real Talk Section (frameless editorial accent rule — zero clunky box colliding with dock)
        if (!empty(l.realTalk)) {
            LinearLayout rtBox = new LinearLayout(this);
            rtBox.setOrientation(LinearLayout.HORIZONTAL);
            View accentBar = new View(this);
            GradientDrawable ab = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{THEME_PRIMARY, Art.alpha(THEME_PRIMARY, 0x38)});
            ab.setCornerRadius(dp(99));
            accentBar.setBackground(ab);
            rtBox.addView(accentBar, new LinearLayout.LayoutParams(dp(2.5f), ViewGroup.LayoutParams.MATCH_PARENT));
            LinearLayout rtIn = new LinearLayout(this);
            rtIn.setOrientation(LinearLayout.VERTICAL);
            rtIn.setPadding(dp(14), dp(2), dp(4), dp(4));
            rtIn.addView(sectionLabel("WHAT YOU'LL BUILD"));
            TextView rtV = text(l.realTalk, 14f, DESC_TEXT, false);
            rtV.setLineSpacing(dp(3f), 1.0f);
            LinearLayout.LayoutParams rvp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rvp.topMargin = dp(5);
            rtIn.addView(rtV, rvp);
            rtBox.addView(rtIn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams rbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rbp.topMargin = dp(10); rbp.bottomMargin = dp(14);
            body.addView(rtBox, rbp);
        }

        // ---- 4. Collapsible Drawer A: Comp Details & 5y Benchmark ----
        LinearLayout compBody = new LinearLayout(this);
        compBody.setOrientation(LinearLayout.VERTICAL);
        compBody.setPadding(0, 0, 0, dp(10));
        if (!empty(l.annualBonus)) compBody.addView(compDetailRow("Bonus", l.annualBonus, INK));
        if (!empty(l.signOnBonus)) compBody.addView(compDetailRow("Sign-On", l.signOnBonus, INK));
        if (!empty(l.equityInfo)) compBody.addView(compDetailRow("Equity / RSUs", l.equityInfo, INK));
        if (!empty(l.perksInfo)) compBody.addView(compDetailRow("Perks", l.perksInfo, MUTED));
        compBody.addView(compDetailRow("Experience Fit", yoeFitSummary(l), INK));
        int[] rQ = liveBaseQuartilesForBucket(yoeBucket(l));
        compBody.addView(compDetailRow("Tier P25–P75 (n=" + rQ[3] + ")", "$" + fmtK(rQ[0]) + "–$" + fmtK(rQ[2]) + " · med $" + fmtK(rQ[1]), MUTED));
        if (!empty(l.techStack)) compBody.addView(compDetailRow("Stack", l.techStack, MUTED));
        LinearLayout inspectorCard = new LinearLayout(this);
        inspectorCard.setOrientation(LinearLayout.VERTICAL);
        inspectorCard.setPadding(dp(16), dp(2), dp(16), dp(4));
        inspectorCard.setBackground(null);
        inspectorCard.setPadding(0, dp(8), 0, dp(4));
        LinearLayout.LayoutParams icLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        icLp.topMargin = dp(10); icLp.bottomMargin = dp(12);
        body.addView(inspectorCard, icLp);
        inspectorCard.addView(collapsibleDrawer("Compensation & " + uYoe + "y Benchmark", compBody, false));

        // ---- 5. Collapsible Drawer B: AI Tailor Bullets & Recruiter DM ----
        LinearLayout aiBody = new LinearLayout(this);
        aiBody.setOrientation(LinearLayout.VERTICAL);
        aiBody.setPadding(0, 0, 0, dp(10));
        LinearLayout aiBtns = new LinearLayout(this);
        aiBtns.setOrientation(LinearLayout.HORIZONTAL);
        TextView tBtn = button("Tailor Bullets", false);
        tBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                String stk = empty(l.techStack) ? "TypeScript, React, Python" : l.techStack.replace(" · ", ", ");
                String draft = "- Architected production systems using " + stk + ", aligned directly with " + coWho + "'s " + l.title + " role.\n"
                    + "- Delivered end-to-end engineering impact across " + userYoe() + "+ years (since " + userStartYear + "), improving reliability and latency.\n"
                    + "- Partnered across product and infra to ship high-leverage features from design to launch.";
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("bullets", draft));
                showUndo("Copied 3 tailored bullets", null);
            }
        });
        aiBtns.addView(tBtn, new LinearLayout.LayoutParams(0, dp(38), 1f));
        TextView dmBtn = button("Draft DM", false);
        dmBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                String stk = empty(l.techStack) ? "full-stack systems" : l.techStack.replace(" · ", ", ");
                String dm = "Hi! I'm a Software Engineer (" + userYoe() + " yrs since " + userStartYear + ") focused on " + stk + ". Saw the " + l.title + " opening at " + coWho + " and would love to connect briefly.";
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("dm", dm));
                showUndo("Copied recruiter DM", null);
            }
        });
        LinearLayout.LayoutParams dmp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        dmp.leftMargin = dp(8);
        aiBtns.addView(dmBtn, dmp);
        aiBody.addView(aiBtns);
        inspectorCard.addView(collapsibleDrawer("AI Tailor & Recruiter DM", aiBody, false));

        // ---- 6. Collapsible Drawer C: Pipeline Stage & Notes ----
        LinearLayout noteBody = new LinearLayout(this);
        noteBody.setOrientation(LinearLayout.VERTICAL);
        noteBody.setPadding(0, 0, 0, dp(10));
        final LinearLayout stRow = new LinearLayout(this);
        stRow.setOrientation(LinearLayout.HORIZONTAL);
        final String[][] stages = {{"saved", "Saved"}, {"applied", "Applied"}, {"interview", "Interview"}};
        final String curStage = stageOf(l.id);
        for (int i = 0; i < stages.length; i++) {
            final String stKey = stages[i][0];
            boolean on = stKey.equals(curStage);
            TextView pBtn = text(stages[i][1], 12.5f, on ? ON_INK : MUTED, on);
            pBtn.setGravity(Gravity.CENTER);
            pBtn.setBackground(litCapsule(on));
            pBtn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.saveChime(v, !stKey.equals(stageOf(l.id)));
                    if (stKey.equals(stageOf(l.id))) {
                        setStage(l.id, "");
                        saved.remove(l.id);
                        prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
                    } else {
                        setStage(l.id, stKey);
                        if ("applied".equals(stKey) && prefs.getLong("appliedAt_" + l.id, 0L) == 0L) {
                            prefs.edit().putLong("appliedAt_" + l.id, System.currentTimeMillis()).apply();
                        }
                    }
                    FlipAnimator.pop(v);
                    if (syncSaveAndStages[0] != null) syncSaveAndStages[0].run();
                    rescoreAndRender();
                }
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, dp(34), 1f);
            if (i > 0) slp.leftMargin = dp(8);
            stRow.addView(pBtn, slp);
        }
        noteBody.addView(stRow);
        final EditText noteIn = new EditText(this);
        noteIn.setHint("Add referral, recruiter, or interview notes…");
        noteIn.setHintTextColor(FAINT);
        noteIn.setTextColor(INK);
        noteIn.setTextSize(13.5f);
        noteIn.setMinLines(2);
        noteIn.setGravity(Gravity.TOP | Gravity.LEFT);
        noteIn.setPadding(dp(12), dp(10), dp(12), dp(10));
        noteIn.setBackground(matteBox(false, dp(10)));
        String existingNote = leadNotes.containsKey(l.id) ? leadNotes.get(l.id) : "";
        noteIn.setText(existingNote);
        noteIn.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) {
                String txt = s.toString().trim();
                if (txt.isEmpty()) leadNotes.remove(l.id); else leadNotes.put(l.id, txt);
                saveLeadNotes();
            }
        });
        LinearLayout.LayoutParams nip = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nip.topMargin = dp(10);
        noteBody.addView(noteIn, nip);
        inspectorCard.addView(collapsibleDrawer("Pipeline Stage & Notes", noteBody, !empty(existingNote)));

        // Description is now rendered immediately at the top for zero bloat

        // ---- 8. FLOATING PHOTOREALISTIC LIQUID-GLASS ACTION DOCK (Pass | Save | Apply ↗) ----
        FrameLayout dockGlass = new FrameLayout(this);
        dockGlass.setBackgroundColor(Color.TRANSPARENT);
        dockGlass.setClickable(true);
        LiquidGlassLensView detailLens = new LiquidGlassLensView(this);
        detailLens.setFallbackBaseColor(fullSheetGlassColors()[1]);
        detailLens.setSources(backdrop, sv);
        detailLens.setOptics(16f, 16f, 16f, 16f, 15f, 18f, 4.0f, navGlassTintColor(), THEME_PRIMARY, lightMode);
        dockGlass.addView(detailLens, matchFrame());
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(10), dp(8), dp(8), dp(8));
        dockGlass.addView(dock, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout.LayoutParams dgLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(60), Gravity.BOTTOM);
        dgLp.leftMargin = dp(12);
        dgLp.rightMargin = dp(12);
        dgLp.bottomMargin = dp(16) + insetBottom;
        focusSheet.addView(dockGlass, dgLp);

        TextView passBtn = text("Pass", 14.5f, CORAL, true);
        passBtn.setGravity(Gravity.CENTER);
        passBtn.setBackgroundColor(Color.TRANSPARENT);
        passBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                hideLeadWithUndo(l, v);
                closeDetail();
            }
        });
        dock.addView(passBtn, new LinearLayout.LayoutParams(0, dp(44), 0.78f));

        View sep1 = new View(this);
        sep1.setBackgroundColor(lightMode ? 0x1F000000 : 0x22FFFFFF);
        dock.addView(sep1, new LinearLayout.LayoutParams(Math.max(1, dp(0.8f)), dp(22)));

        final boolean isSav = saved.contains(l.id);
        final TextView saveBtn = text(isSav ? "Saved ✓" : "Save", 14.5f, isSav ? EMERALD : INK, true);
        saveBtnRef[0] = saveBtn;
        syncSaveAndStages[0] = new Runnable() {
            public void run() {
                boolean nowSav = saved.contains(l.id);
                saveBtn.setText(nowSav ? "Saved ✓" : "Save");
                saveBtn.setTextColor(nowSav ? EMERALD : INK);
                FlipAnimator.pop(saveBtn);
                String nowSt = stageOf(l.id);
                for (int si = 0; si < stRow.getChildCount() && si < stages.length; si++) {
                    View c = stRow.getChildAt(si);
                    if (!(c instanceof TextView)) continue;
                    TextView sb = (TextView) c;
                    boolean sOn = stages[si][0].equals(nowSt);
                    sb.setTextColor(sOn ? ON_INK : MUTED);
                    sb.setTypeface(null, sOn ? Typeface.BOLD : Typeface.NORMAL);
                    sb.setBackground(litCapsule(sOn));
                }
            }
        };
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setBackgroundColor(Color.TRANSPARENT);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                toggleSavedWithFeedback(l);
                syncSaveAndStages[0].run();
            }
        });
        dock.addView(saveBtn, new LinearLayout.LayoutParams(0, dp(44), 0.88f));

        TextView applyBtn = text("Apply ↗", 15f, lightMode ? 0xFFFFFFFF : 0xFF07090F, true);
        applyBtn.setGravity(Gravity.CENTER);
        applyBtn.setBackground(panel(lightMode ? 0xFF111113 : 0xFFECECEE, 0, dp(10), 0));
        applyBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                openUrl(l.url);
            }
        });
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(0, dp(44), 1.38f);
        abLp.leftMargin = dp(6);
        dock.addView(applyBtn, abLp);
    }

    private View compDetailRow(String label, String value, int valueColor) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(9), 0, dp(9));
        TextView k = text(label, 12.5f, MUTED, false);
        r.addView(k, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = text(value, 13, valueColor, true);
        v.setGravity(Gravity.RIGHT);
        r.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View hr = new View(this);
        hr.setBackgroundColor(STROKE);
        wrap.addView(hr, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.5f))));
        return wrap;
    }

    /** On-demand background fetch of the full uncut job description when the index only cached a 600-char snippet. */
    private void fetchFullDescriptionAsync(final Lead l, final LinearLayout descWrap) {
        final String targetId = l.id;
        final TextView loadingHint = text("Loading full job description…", 12.5f, FAINT, false);
        loadingHint.setPadding(0, dp(10), 0, 0);
        descWrap.addView(loadingHint);
        new Thread(new Runnable() {
            public void run() {
                String full = null;
                try {
                    String u = l.url;
                    // 1. Greenhouse direct JSON API (boards.greenhouse.io, job-boards.greenhouse.io, or ?gh_jid=...)
                    Matcher gm = Pattern.compile("(?:job-)?boards\\.greenhouse\\.io/([^/]+)/jobs/(\\d+)").matcher(u);
                    String ghBoard = null, ghId = null;
                    if (gm.find()) {
                        ghBoard = gm.group(1);
                        ghId = gm.group(2);
                    } else {
                        Matcher gq = Pattern.compile("[?&]gh_jid=(\\d+)").matcher(u);
                        if (gq.find() && !empty(l.company)) {
                            ghBoard = l.company.toLowerCase(Locale.US).replaceAll("[^a-z0-9]+", "");
                            ghId = gq.group(1);
                        }
                    }
                    if (!empty(ghBoard) && !empty(ghId)) {
                        String raw = httpGet("https://boards-api.greenhouse.io/v1/boards/" + ghBoard + "/jobs/" + ghId, 1024 * 1024);
                        String html = new JSONObject(raw).optString("content", "");
                        if (!empty(html)) full = htmlToPlainText(android.text.Html.fromHtml(html, android.text.Html.FROM_HTML_MODE_LEGACY).toString());
                    }
                    // 2. Lever direct JSON API
                    if (empty(full)) {
                        Matcher lm = Pattern.compile("jobs\\.lever\\.co/([^/]+)/([a-f0-9\\-]+)").matcher(u);
                        if (lm.find()) {
                            String raw = httpGet("https://api.lever.co/v0/postings/" + lm.group(1) + "/" + lm.group(2), 1024 * 1024);
                            JSONObject j = new JSONObject(raw);
                            StringBuilder sb = new StringBuilder();
                            sb.append(j.optString("descriptionPlain", ""));
                            JSONArray lists = j.optJSONArray("lists");
                            if (lists != null) {
                                for (int i = 0; i < lists.length(); i++) {
                                    JSONObject it = lists.optJSONObject(i);
                                    if (it == null) continue;
                                    sb.append("\n\n").append(it.optString("text", "")).append("\n")
                                      .append(htmlToPlainText(it.optString("content", "")));
                                }
                            }
                            if (sb.length() > 200) full = sb.toString().trim();
                        }
                    }
                    // 3. Workday CXS direct jobPostingInfo JSON API
                    if (empty(full) && u != null && u.contains("myworkdayjobs.com/")) {
                        Matcher wm = Pattern.compile("https://([^.]+)\\.(wd\\d+\\.myworkdayjobs\\.com)/(?:[a-z]{2}-[A-Z]{2}/)?([^/]+)(/job/[^?#]+)").matcher(u);
                        if (wm.find()) {
                            String raw = httpGet("https://" + wm.group(1) + "." + wm.group(2) + "/wday/cxs/" + wm.group(1) + "/" + wm.group(3) + wm.group(4), 1024 * 1024);
                            JSONObject info = new JSONObject(raw).optJSONObject("jobPostingInfo");
                            if (info != null) {
                                String html = info.optString("jobDescription", "");
                                if (!empty(html)) full = htmlToPlainText(decodeEntities(html));
                            }
                        }
                    }
                    // 4. SmartRecruiters direct posting JSON API
                    if (empty(full) && u != null && u.contains("jobs.smartrecruiters.com/")) {
                        Matcher sm = Pattern.compile("jobs\\.smartrecruiters\\.com/([^/]+)/([0-9a-zA-Z\\-]+)").matcher(u);
                        if (sm.find()) {
                            String raw = httpGet("https://api.smartrecruiters.com/v1/companies/" + sm.group(1) + "/postings/" + sm.group(2), 1024 * 1024);
                            JSONObject ad = new JSONObject(raw).optJSONObject("jobAd");
                            JSONObject secs = ad != null ? ad.optJSONObject("sections") : null;
                            if (secs != null) {
                                StringBuilder sb = new StringBuilder();
                                for (String sk : new String[]{"jobDescription", "qualifications", "additionalInformation"}) {
                                    JSONObject so = secs.optJSONObject(sk);
                                    if (so != null && !empty(so.optString("text"))) {
                                        if (sb.length() > 0) sb.append("\n\n");
                                        sb.append(htmlToPlainText(decodeEntities(so.optString("text"))));
                                    }
                                }
                                if (sb.length() > 100) full = sb.toString().trim();
                            }
                        }
                    }
                    // 5. Generic clean HTML page extraction fallback (JSON-LD description OR Ashby descriptionHtml)
                    if (empty(full) && u != null && (u.startsWith("https://") || u.startsWith("http://"))) {
                        String html = httpGet(u, 512 * 1024);
                        if (!empty(html)) {
                            Matcher jld = Pattern.compile("(?is)\"(?:description|descriptionHtml|descriptionPlain)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.){200,25000})\"").matcher(html);
                            if (jld.find()) {
                                String unesc = new JSONObject("{\"d\":\"" + jld.group(1) + "\"}").optString("d", "");
                                if (!empty(unesc)) full = htmlToPlainText(unesc);
                            }
                        }
                    }
                } catch (Throwable ignored) {}
                final String finalFull = full;
                main.post(new Runnable() {
                    public void run() {
                        l.fullDescFetched = true;
                        if (destroyed || isFinishing()) return;
                        if (!empty(finalFull) && finalFull.length() > (l.description == null ? 0 : l.description.length() + 40)) {
                            l.description = finalFull;
                            l.scoreHay = null;
                            if (!hasPay(l)) {
                                String pt = extractPayText(finalFull);
                                if (!empty(pt)) {
                                    l.payText = pt;
                                    l.payAmount = parsePayAmount(pt);
                                }
                            }
                            extractCompAndWorkMetadata(l);
                            score(l, skills());
                            benchmarksDirty = true;
                            insightsCacheKey = "";
                            if (feedAdapter != null) feedAdapter.notifyDataSetChanged();
                            saveCachedLeadsAsync(new ArrayList<>(allLeads));
                            if (descWrap.getWindowToken() != null) {
                                descWrap.removeView(loadingHint);
                                FlipAnimator.begin(descWrap, 260L);
                                descWrap.removeAllViews();
                                addFormattedDescription(descWrap, finalFull);
                            }
                        } else if (descWrap.getWindowToken() != null) {
                            descWrap.removeView(loadingHint);
                        }
                    }
                });
            }
        }, "FullDescFetch").start();
    }

    private void addFormattedDescription(LinearLayout body, String description) {
        String d = empty(description) ? "No description was provided by this source." : description.replaceAll("(?im)^\\s*Compensation:\\s*null\\s*\\n*", "").trim();
        // Decode common HTML entities & clean HTML strip spacing artifacts (e.g. "JLL ’s" -> "JLL’s", "Type:Contract" -> "Type: Contract")
        d = decodeEntities(d).replaceAll("([A-Za-z]):([A-Za-z0-9$])", "$1: $2");
        d = d.replaceAll("(\\w)\\s+([’'](?:s|t|re|ve|ll|d|m)\\b)", "$1$2");
        d = d.replaceAll(" +([,.;:!?])", "$1");
        // Drop broken short trailing truncated bullet/clause (e.g. "• Serve as the primary subject matter...")
        String[] rawBlocks = d.split("\\n\\s*\\n");
        List<String> cleanBlocks = new ArrayList<>();
        for (String rb : rawBlocks) {
            String t = rb.trim();
            if (!t.isEmpty()) cleanBlocks.add(t);
        }
        if (cleanBlocks.size() >= 2) {
            String last = cleanBlocks.get(cleanBlocks.size() - 1);
            boolean stubTail = (last.endsWith("...") || last.endsWith("…")) && last.length() < 90;
            if (stubTail) {
                cleanBlocks.remove(cleanBlocks.size() - 1);
                if (!cleanBlocks.isEmpty() && looksLikeHeading(cleanBlocks.get(cleanBlocks.size() - 1))) {
                    cleanBlocks.remove(cleanBlocks.size() - 1);
                }
            }
        }
        // If trailing block ends mid-sentence from a feed snippet cut (e.g. "- Implement secure aut" or "...throughout the po"),
        // drop short broken bullet fragments completely, or trim longer paragraphs cleanly to a word boundary + ellipsis.
        if (!cleanBlocks.isEmpty()) {
            String last = cleanBlocks.get(cleanBlocks.size() - 1);
            boolean endsCleanly = last.endsWith(".") || last.endsWith("!") || last.endsWith("?")
                || last.endsWith(")") || last.endsWith("\"") || last.endsWith("”") || last.endsWith("…") || last.endsWith("...");
            if (!endsCleanly && !looksLikeHeading(last)) {
                if (cleanBlocks.size() >= 2 && last.length() < 75) {
                    cleanBlocks.remove(cleanBlocks.size() - 1);
                    if (!cleanBlocks.isEmpty() && looksLikeHeading(cleanBlocks.get(cleanBlocks.size() - 1))) {
                        cleanBlocks.remove(cleanBlocks.size() - 1);
                    }
                } else {
                    int lastSp = last.lastIndexOf(' ');
                    if (lastSp > 12) {
                        String trimmed = last.substring(0, lastSp).replaceAll("[,;:\\-\\s]+$", "");
                        trimmed = trimmed.replaceAll("(?i)\\s+(?:the|a|an|to|of|for|in|with|and|or)$", "");
                        cleanBlocks.set(cleanBlocks.size() - 1, trimmed + "…");
                    }
                }
            }
        }
        android.text.SpannableStringBuilder ssb = new android.text.SpannableStringBuilder();
        for (String block : cleanBlocks) {
            if (block.isEmpty()) continue;
            if (ssb.length() > 0) ssb.append("\n\n");
            if (looksLikeHeading(block)) {
                int s = ssb.length();
                ssb.append(block);
                ssb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), s, ssb.length(), 0);
                ssb.setSpan(new android.text.style.ForegroundColorSpan(INK), s, ssb.length(), 0);
            } else {
                String[] lines = block.split("\n");
                for (int i = 0; i < lines.length; i++) {
                    String ln = lines[i].trim();
                    if (ln.isEmpty()) continue;
                    if (i > 0) ssb.append("\n");
                    if (ln.startsWith("- ") || ln.startsWith("* ")) {
                        ssb.append("• ").append(ln.substring(2).trim());
                    } else {
                        ssb.append(ln);
                    }
                }
            }
        }
        TextView tv = new TextView(this);
        tv.setText(ssb);
        tv.setTextColor(DESC_TEXT);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        tv.setLineSpacing(dp(4), 1.0f);
        body.addView(tv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private boolean looksLikeHeading(String block) {
        if (block.indexOf('\n') >= 0) return false;
        if (block.length() > 64) return false;
        String lower = block.toLowerCase(Locale.US);
        if (lower.endsWith(".")) return false;
        if (lower.endsWith(":") && block.length() <= 48) return true;
        return lower.startsWith("about") || lower.startsWith("responsibil")
            || lower.startsWith("qualification") || lower.startsWith("requirements")
            || lower.startsWith("what we") || lower.startsWith("what you")
            || lower.startsWith("who you") || lower.startsWith("why ")
            || lower.startsWith("the role") || lower.startsWith("our team")
            || lower.startsWith("job summary") || lower.startsWith("overview")
            || lower.startsWith("minimum") || lower.startsWith("preferred")
            || lower.startsWith("nice to have") || lower.startsWith("bonus")
            || lower.startsWith("tech stack") || lower.startsWith("skills")
            || lower.startsWith("compensation") || lower.startsWith("salary")
            || lower.startsWith("equity") || lower.startsWith("benefits")
            || lower.startsWith("perks") || lower.startsWith("how to apply");
    }

    private void openDailyTriage(final int doneCount, final Set<String> skipped) {
        if (detailOverlay == null) return;
        detailOverlay.removeAllViews();
        detailOverlay.setVisibility(View.VISIBLE);
        detailOverlay.setAlpha(1f);
        detailOverlay.setTranslationY(0f);
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        setSpatialDepth(1f);
        detailOverlay.setBackgroundColor(lightMode ? 0x260B0E17 : 0x4403040A);

        // Build finite queue of up to (15 - doneCount) high-signal diverse IC SWE drops
        Lead nextLead = null;
        if (doneCount < 15) {
            Set<String> seenCos = new HashSet<>();
            List<Lead> cand = new ArrayList<>();
            long now = System.currentTimeMillis();
            for (Lead x : allLeads) {
                if (x.nonUsdCurrency || x.junk || x.irrelevantRole) continue;
                if (hidden.contains(x.id) || saved.contains(x.id) || isViewed(x) || skipped.contains(x.id)) continue;
                if (!"gig".equals(x.type)) continue;
                if ("excluded".equals(x.roleTrack)) continue;
                if ("management".equals(x.roleLevel) || "junior".equals(x.roleLevel)) continue;
                if (!x.usExplicit && !x.isRemote) continue;
                if (isForeignLocked(x)) continue;
                if (x.postedAt > 0 && (now - x.postedAt) >= 60L * 86400000L) continue;
                cand.add(x);
            }
            Collections.sort(cand, new Comparator<Lead>() {
                public int compare(Lead a, Lead b) {
                    int af = (a.postedAt > 0 && (System.currentTimeMillis() - a.postedAt) <= 14L * 86400000L) ? 12 : 0;
                    int bf = (b.postedAt > 0 && (System.currentTimeMillis() - b.postedAt) <= 14L * 86400000L) ? 12 : 0;
                    int ap = a.baseMid >= 180000 ? 10 : (a.baseMid >= 140000 ? 5 : 0);
                    int bp = b.baseMid >= 180000 ? 10 : (b.baseMid >= 140000 ? 5 : 0);
                    return Integer.compare(b.score + bf + bp, a.score + af + ap);
                }
            });
            for (Lead x : cand) {
                String ck = empty(x.company) ? x.source : x.company.toLowerCase(Locale.US);
                if (!seenCos.add(ck)) continue;
                nextLead = x;
                break;
            }
        }

        final FrameLayout triageWrap = new FrameLayout(this);
        detailOverlay.addView(triageWrap, matchFrame());

        final FrameLayout triageGlassScene = new FrameLayout(this);
        GradientDrawable dGlass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fullSheetGlassColors());
        triageGlassScene.setBackground(dGlass);
        triageWrap.addView(triageGlassScene, matchFrame());

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(insetLeft, insetTop + dp(8), insetRight, insetBottom);
        triageGlassScene.addView(shell, matchFrame());

        // Centered subtle Focus Sheet drag pill
        View dragPill = new View(this);
        GradientDrawable dragBg = new GradientDrawable();
        dragBg.setCornerRadius(dp(99));
        dragBg.setColor(lightMode ? 0x33000000 : 0x38FFFFFF);
        dragPill.setBackground(dragBg);
        LinearLayout.LayoutParams dragLp = new LinearLayout.LayoutParams(dp(38), dp(4));
        dragLp.gravity = Gravity.CENTER_HORIZONTAL;
        dragLp.bottomMargin = dp(4);
        shell.addView(dragPill, dragLp);

        // Clean Frameless Top Bar: Circular Back Orb + Daily 15 + Plain Count + Skip
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(18), dp(6), dp(18), dp(8));

        FrameLayout backOrb = new FrameLayout(this);
        backOrb.setClickable(true);
        backOrb.setBackground(framelessHover(8));
        backOrb.addView(icon("back", INK, dp(18)), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        backOrb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(v); closeDetail(); } });
        attachPressSpring(backOrb);
        top.addView(backOrb, new LinearLayout.LayoutParams(dp(38), dp(38)));

        TextView tHdr = text("Daily 15", 17f, INK, true);
        tHdr.setGravity(Gravity.CENTER);
        top.addView(tHdr, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView stepTxt = text(nextLead == null ? "15 / 15" : ((doneCount + 1) + " / 15"), 12.5f, MUTED, true);
        stepTxt.setFontFeatureSettings("tnum");
        top.addView(stepTxt);

        final LinearLayout contentCol = new LinearLayout(this);
        contentCol.setOrientation(LinearLayout.VERTICAL);

        if (nextLead != null) {
            final Lead skipLead = nextLead;
            TextView skipTop = text("  ·  Skip →", 12.5f, colSapphire(), true);
            skipTop.setPadding(dp(2), dp(6), 0, dp(6));
            skipTop.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    tap(v);
                    skipped.add(skipLead.id);
                    contentCol.animate().translationX(-dp(90)).alpha(0f).setDuration(150L)
                        .withLayer().withEndAction(new Runnable() {
                            public void run() { openDailyTriage(doneCount, skipped); }
                        }).start();
                }
            });
            top.addView(skipTop);
        }
        shell.addView(top);

        // Slim 2dp Sapphire-to-Emerald Progress Hairline
        int progStep = nextLead == null ? 15 : Math.min(15, doneCount + 1);
        LinearLayout progTrack = new LinearLayout(this);
        progTrack.setOrientation(LinearLayout.HORIZONTAL);
        progTrack.setBackgroundColor(lightMode ? 0x12000000 : 0x18FFFFFF);
        View progFill = new View(this);
        progFill.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            new int[]{colSapphire(), colEmerald()}));
        progTrack.addView(progFill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, progStep));
        progTrack.addView(new View(this), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, Math.max(0, 15 - progStep)));
        LinearLayout.LayoutParams ptlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2));
        ptlp.leftMargin = dp(20); ptlp.rightMargin = dp(20); ptlp.bottomMargin = dp(10);
        shell.addView(progTrack, ptlp);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22), dp(8), dp(22), dp(120) + insetBottom);
        sv.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        if (nextLead == null) {
            TextView iz = text("INBOX ZERO", 11.5f, colEmerald(), true);
            iz.setLetterSpacing(0.14f);
            LinearLayout.LayoutParams izp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            izp.topMargin = dp(24);
            body.addView(iz, izp);

            TextView doneTitle = text("Today's 15 drops cleared.", 26f, INK, true);
            doneTitle.setLetterSpacing(-0.025f);
            LinearLayout.LayoutParams dtp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dtp.topMargin = dp(8);
            body.addView(doneTitle, dtp);

            TextView sub = text("Your saves and passes automatically refine Radar rankings.", 14.5f, MUTED, false);
            LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sbp.topMargin = dp(6); sbp.bottomMargin = dp(24);
            body.addView(sub, sbp);

            body.addView(editorialHairline());
            body.addView(editorialChevronRow("Load 15 More Drops", "Next batch", colSapphire(), new Runnable() {
                public void run() { openDailyTriage(0, new HashSet<String>()); }
            }));
            body.addView(editorialHairline());
            return;
        }

        final Lead l = nextLead;
        String who = empty(l.company) ? l.source : l.company;
        String age = postedLabel(l.postedAt);

        // Frameless Editorial Triage Flow (ZERO outer card box!)
        contentCol.setPivotX(0f);

        LinearLayout coRow = new LinearLayout(this);
        coRow.setOrientation(LinearLayout.HORIZONTAL);
        coRow.setGravity(Gravity.CENTER_VERTICAL);
        View logoV = companyLogoView(who, 34);
        LinearLayout.LayoutParams lgp = new LinearLayout.LayoutParams(dp(34), dp(34));
        lgp.rightMargin = dp(12);
        coRow.addView(logoV, lgp);
        LinearLayout coMeta = new LinearLayout(this);
        coMeta.setOrientation(LinearLayout.VERTICAL);
        coMeta.addView(text(who, 15.5f, INK, true));
        String locSub = (!empty(l.meta) ? l.meta : "") + (!empty(age) ? ((!empty(l.meta) ? " · " : "") + age) : "");
        coMeta.addView(text(empty(locSub) ? "Live" : locSub, 12.5f, MUTED, false));
        coRow.addView(coMeta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        contentCol.addView(coRow);

        TextView tiV = text(cleanDisplayTitle(l), 26f, INK, true);
        tiV.setLetterSpacing(-0.025f);
        tiV.setLineSpacing(dp(2), 1.0f);
        LinearLayout.LayoutParams tilp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tilp.topMargin = dp(14);
        contentCol.addView(tiV, tilp);

        LinearLayout compLine = new LinearLayout(this);
        compLine.setOrientation(LinearLayout.HORIZONTAL);
        compLine.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = dp(10);
        TextView payV = text(hasPay(l) ? displayPay(l) : "Compensation unlisted", 20f, hasPay(l) ? INK : MUTED, true);
        payV.setFontFeatureSettings("tnum");
        compLine.addView(payV);
        if (l.totalCompEst > l.baseMid + 5000 && hasPay(l)) {
            TextView tcV = text("  ·  ~$" + fmtK(l.totalCompEst) + " Est. TC", 14f, colGold(), true);
            tcV.setFontFeatureSettings("tnum");
            compLine.addView(tcV);
        }
        contentCol.addView(compLine, clp);

        if (!empty(l.highlights)) {
            TextView hiV = text(l.highlights, 12.5f, colEmerald(), true);
            LinearLayout.LayoutParams hip = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hip.topMargin = dp(6);
            contentCol.addView(hiV, hip);
        }

        if (!empty(l.techStack)) {
            TextView stV = text(l.techStack, 12.5f, colSapphire(), false);
            LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            stp.topMargin = dp(8);
            contentCol.addView(stV, stp);
        }

        View hr = editorialHairline();
        LinearLayout.LayoutParams hrlp = (LinearLayout.LayoutParams) hr.getLayoutParams();
        hrlp.topMargin = dp(16); hrlp.bottomMargin = dp(16);
        hr.setLayoutParams(hrlp);
        contentCol.addView(hr);

        // Full Editorial Description (same uncut parser + live ATS fetch as Detail view!)
        final LinearLayout descWrap = new LinearLayout(this);
        descWrap.setOrientation(LinearLayout.VERTICAL);
        descWrap.setPadding(0, 0, 0, dp(16));
        addFormattedDescription(descWrap, l.description);
        contentCol.addView(descWrap);
        String rawD = l.description == null ? "" : l.description.trim();
        boolean looksTruncated = rawD.length() < 1800
            || (!rawD.endsWith(".") && !rawD.endsWith("!") && !rawD.endsWith("?") && !rawD.endsWith(")") && !rawD.endsWith("\""));
        if (!empty(l.url) && !l.fullDescFetched && looksTruncated) {
            fetchFullDescriptionAsync(l, descWrap);
        }

        contentCol.addView(editorialHairline());
        LinearLayout detRow = new LinearLayout(this);
        detRow.setOrientation(LinearLayout.HORIZONTAL);
        detRow.setGravity(Gravity.CENTER_VERTICAL);
        detRow.setPadding(0, dp(14), 0, dp(14));
        TextView openFull = text("Full Role Breakdown & Benchmarks  ›", 13.5f, INK, true);
        openFull.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { tap(v); hasSourceRect = v.getGlobalVisibleRect(lastSourceRect); openDetail(l); }
        });
        detRow.addView(openFull, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!empty(l.company)) {
            TextView lv = text("Levels.fyi ↗", 13f, colSapphire(), true);
            lv.setPadding(dp(12), dp(4), 0, dp(4));
            lv.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(v); openUrl(buildLevelsUrl(l.company)); } });
            detRow.addView(lv);
        }
        contentCol.addView(detRow);
        contentCol.addView(editorialHairline());

        body.addView(contentCol);
        contentCol.setScaleX(0.97f);
        contentCol.setScaleY(0.97f);
        contentCol.setTranslationY(dp(14));
        contentCol.setAlpha(0f);
        contentCol.animate().scaleX(1f).scaleY(1f).translationY(0f).alpha(1f).setDuration(220L)
            .setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f)).withLayer().start();

        // Floating Liquid-Glass Triage Dock (Pass | Save | Apply ↗) as sibling of triageGlassScene
        FrameLayout dockGlass = new FrameLayout(this);
        dockGlass.setBackgroundColor(Color.TRANSPARENT);
        dockGlass.setClickable(true);
        LinearLayout dock = new LinearLayout(this);
        dock.setOrientation(LinearLayout.HORIZONTAL);
        dock.setGravity(Gravity.CENTER_VERTICAL);
        dock.setPadding(dp(10), dp(8), dp(8), dp(8));
        dockGlass.addView(dock, matchFrame());
        FrameLayout.LayoutParams dgLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(60), Gravity.BOTTOM);
        dgLp.leftMargin = dp(12); dgLp.rightMargin = dp(12); dgLp.bottomMargin = dp(16) + insetBottom;
        triageWrap.addView(dockGlass, dgLp);
        LiquidGlassEffect.attach(triageGlassScene, dockGlass, dp(30), lightMode);

        TextView passBtn = text("Pass", 14.5f, CORAL, true);
        passBtn.setGravity(Gravity.CENTER);
        passBtn.setBackgroundColor(Color.TRANSPARENT);
        passBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                tap(v);
                hidden.add(l.id);
                prefs.edit().putStringSet("hidden", new HashSet<>(hidden)).apply();
                rescoreAndRender();
                contentCol.animate().translationX(-dp(150)).rotation(-3f).alpha(0f).setDuration(180L)
                    .withLayer().withEndAction(new Runnable() {
                        public void run() { openDailyTriage(doneCount + 1, skipped); }
                    }).start();
            }
        });
        dock.addView(passBtn, new LinearLayout.LayoutParams(0, dp(44), 0.78f));

        View dSep = new View(this);
        dSep.setBackgroundColor(lightMode ? 0x1F000000 : 0x22FFFFFF);
        dock.addView(dSep, new LinearLayout.LayoutParams(Math.max(1, dp(0.8f)), dp(22)));

        TextView saveBtn = text("Save", 14.5f, colEmerald(), true);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setBackgroundColor(Color.TRANSPARENT);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                saved.add(l.id);
                setStage(l.id, "saved");
                prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
                rescoreAndRender();
                contentCol.animate().translationX(dp(150)).rotation(3f).alpha(0f).setDuration(180L)
                    .withLayer().withEndAction(new Runnable() {
                        public void run() { openDailyTriage(doneCount + 1, skipped); }
                    }).start();
            }
        });
        dock.addView(saveBtn, new LinearLayout.LayoutParams(0, dp(44), 0.88f));

        TextView applyBtn = text("Apply ↗", 15f, lightMode ? 0xFFFFFFFF : 0xFF07090F, true);
        applyBtn.setGravity(Gravity.CENTER);
        applyBtn.setBackground(panel(lightMode ? 0xFF111113 : 0xFFECECEE, 0, dp(10), 0));
        attachPressSpring(applyBtn);
        applyBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                saved.add(l.id);
                setStage(l.id, "applied");
                prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
                openUrl(l.url);
                rescoreAndRender();
                contentCol.animate().translationX(dp(150)).rotation(3f).alpha(0f).setDuration(180L)
                    .withLayer().withEndAction(new Runnable() {
                        public void run() { openDailyTriage(doneCount + 1, skipped); }
                    }).start();
            }
        });
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(0, dp(44), 1.38f);
        abLp.leftMargin = dp(6);
        dock.addView(applyBtn, abLp);
    }

    private void navigateDetailRelative(Lead current, int delta) {
        if (current == null || renderedLeads.isEmpty()) return;
        int idx = -1;
        for (int i = 0; i < renderedLeads.size(); i++) {
            if (current.id != null && current.id.equals(renderedLeads.get(i).id)) { idx = i; break; }
        }
        int nextIdx = idx + delta;
        if (nextIdx < 0 || nextIdx >= renderedLeads.size()) {
            haptics.tick(detailOverlay);
            return;
        }
        Lead target = renderedLeads.get(nextIdx);
        markSeen(target);
        haptics.tick(detailOverlay);
        detailSlideDir = delta > 0 ? 1 : -1;
        showDetail(target, false);
    }

    private void attachDetailGestures(final View focusSheet, final ScrollView sv, final Lead currentLead) {
        final float[] down = new float[2];
        final boolean[] tracking = {false};
        final int[] mode = {0}; // 0=none, 1=vertical dismiss, 2=horizontal prev/next
        final float dismissThreshold = dp(110);
        final float horizThreshold = dp(92);
        View.OnTouchListener l = new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        down[0] = ev.getRawX();
                        down[1] = ev.getRawY();
                        tracking[0] = true;
                        mode[0] = 0;
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        if (!tracking[0]) {
                            down[0] = ev.getRawX();
                            down[1] = ev.getRawY();
                            tracking[0] = true;
                            mode[0] = 0;
                            return false;
                        }
                        float dx = ev.getRawX() - down[0];
                        float dy = ev.getRawY() - down[1];
                        if (mode[0] == 0) {
                            if (dy > touchSlop * 2.0f && Math.abs(dy) > Math.abs(dx) * 1.5f && sv.getScrollY() <= 2) {
                                mode[0] = 1;
                                down[1] = ev.getRawY();
                                dy = 0f;
                            } else if (Math.abs(dx) > touchSlop * 2.2f && Math.abs(dx) > Math.abs(dy) * 1.7f) {
                                mode[0] = 2;
                                down[0] = ev.getRawX();
                                dx = 0f;
                            }
                        }
                        if (mode[0] == 1) {
                            float ty = Math.max(0f, dy);
                            focusSheet.setTranslationY(ty);
                            float p = Math.min(1f, ty / dp(360));
                            focusSheet.setScaleX(1f - p * 0.06f);
                            focusSheet.setScaleY(1f - p * 0.06f);
                            detailOverlay.setAlpha(1f - p * 0.45f);
                        setSpatialDepth(1f - p);
                            return true;
                        } else if (mode[0] == 2) {
                            focusSheet.setTranslationX(dx * 0.42f);
                            return true;
                        }
                        return false;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        boolean wasTracking = tracking[0];
                        tracking[0] = false;
                        int m = mode[0];
                        mode[0] = 0;
                        if (!wasTracking) return false;
                        if (m == 1) {
                            if (focusSheet.getTranslationY() > dismissThreshold) {
                                haptics.tick(focusSheet);
                                closeDetail();
                            } else {
                                focusSheet.animate().translationY(0f).scaleX(1f).scaleY(1f)
                                    .setDuration(200).setInterpolator(new DecelerateInterpolator()).start();
                                detailOverlay.animate().alpha(1f).setDuration(180).start();
                        setSpatialDepth(1f);
                            }
                            return true;
                        } else if (m == 2) {
                            float tx = focusSheet.getTranslationX();
                            focusSheet.animate().translationX(0f).setDuration(180)
                                .setInterpolator(new DecelerateInterpolator()).start();
                            if (tx < -horizThreshold * 0.42f) {
                                navigateDetailRelative(currentLead, +1);
                            } else if (tx > horizThreshold * 0.42f) {
                                navigateDetailRelative(currentLead, -1);
                            }
                            return true;
                        }
                        return false;
                    }
                }
                return false;
            }
        };
        sv.setOnTouchListener(l);
        focusSheet.setOnTouchListener(l);
    }

    private void closeDetail() {
        if (detailOverlay == null) return;
        hideKeyboard(rootShell);
        if (glassSceneRoot != null) {
            glassSceneRoot.animate().cancel();
            glassSceneRoot.animate().translationX(0f).alpha(1f)
                .setDuration(220L).setInterpolator(new DecelerateInterpolator()).start();
        }
        if (activeFocusSheet != null) {
            activeFocusSheet.animate().cancel();
            if (activeFocusSheet.getTranslationY() > dp(24)) {
                activeFocusSheet.animate().translationY(dp(140)).alpha(0f)
                    .setDuration(200L).setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f)).start();
            } else {
                float shift = getResources().getDisplayMetrics().widthPixels * 0.16f;
                activeFocusSheet.animate().translationX(shift).scaleX(0.985f).scaleY(0.985f).alpha(0f)
                    .setDuration(210L).setInterpolator(new android.view.animation.PathInterpolator(0.22f, 1f, 0.36f, 1f)).start();
            }
        }
        detailOverlay.animate().alpha(0f).setDuration(210L)
            .withEndAction(new Runnable() {
                public void run() {
                    detailOverlay.setVisibility(View.GONE);
                    detailOverlay.removeAllViews();
                    if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.VISIBLE);
                    if (filtersOverlay == null || filtersOverlay.getVisibility() != View.VISIBLE) animateSpatialDepth(0f, 230L);
                    rebuildCategoryChips();
                    render();
                    syncWithWebAsync();
                }
            }).start();
    }

    // --------------------------------------------------- saved pipeline ----

    private void renderSavedTab() { renderSavedTab(true); }

    private void renderSavedTab(boolean animateStagger) {
        if (savedFeed == null || savedStageRow == null) return;
        savedStageRow.removeAllViews();
        int cAll = 0, cSaved = 0, cApplied = 0, cInterview = 0;
        for (Lead l : allLeads) {
            if (!saved.contains(l.id)) continue;
            cAll++;
            String st = stageOf(l.id);
            if ("interview".equals(st)) cInterview++;
            else if ("applied".equals(st)) cApplied++;
            else cSaved++;
        }
        String[][] stages;
        if (cApplied == 0 && cInterview == 0) {
            if ("saved".equals(savedStageFilter)) savedStageFilter = "all";
            stages = new String[][]{
                {"all", "All Saved (" + cAll + ")"},
                {"applied", "Applied (0)"},
                {"interview", "Interview (0)"}
            };
        } else {
            stages = new String[][]{
                {"all", "All (" + cAll + ")"},
                {"saved", "Bookmarked (" + cSaved + ")"},
                {"applied", "Applied (" + cApplied + ")"},
                {"interview", "Interview (" + cInterview + ")"}
            };
        }
        for (final String[] st : stages) {
            boolean on = savedStageFilter.equals(st[0]);
            TextView tabItem = text(st[1], 13.5f, on ? INK : MUTED, on);
            tabItem.setGravity(Gravity.CENTER);
            tabItem.setPadding(dp(8), dp(6), dp(8), dp(10));
            if (on && savedStageThumb != null) {
                final TextView activeStageTab = tabItem;
                savedStageRow.post(new Runnable() {
                    public void run() {
                        FlipAnimator.slideThumb(savedStageThumb, activeStageTab, 0, true);
                    }
                });
            }
            tabItem.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (savedStageFilter.equals(st[0])) return;
                    haptics.tick(v);
                    savedStageFilter = st[0];
                    renderSavedTab(false);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT);
            lp.rightMargin = dp(10);
            savedStageRow.addView(tabItem, lp);
        }

        java.util.Map<String, android.graphics.Rect> firstSaved = FlipAnimator.captureKeyedBounds(savedFeed);
        savedFeed.removeAllViews();
        int shown = 0;
        for (Lead l : allLeads) {
            if (!saved.contains(l.id)) continue;
            String st = stageOf(l.id);
            if (!"all".equals(savedStageFilter)) {
                if ("saved".equals(savedStageFilter) && ("applied".equals(st) || "interview".equals(st))) continue;
                if ("applied".equals(savedStageFilter) && !"applied".equals(st)) continue;
                if ("interview".equals(savedStageFilter) && !"interview".equals(st)) continue;
            }
            View cv = card(l, true);
            FlipAnimator.setKey(cv, "lead:" + l.id);
            savedFeed.addView(cv);
            shown++;
        }
        if (shown == 0) {
            TextView empty = text("Swipe right on any card in Radar to save it here.", 14, MUTED, false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(20), dp(64), dp(20), dp(20));
            savedFeed.addView(empty);
        } else if (!firstSaved.isEmpty() && !animateStagger) {
            FlipAnimator.playKeyedFlip(savedFeed, firstSaved, 260L);
        } else if (animateStagger) {
            FlipAnimator.staggerChildren(savedFeed, 14L, dp(10));
        }
    }

    // --------------------------------------------------- sources tab -------

    private FrameLayout minimalistSwitch(boolean on) {
        FrameLayout track = new FrameLayout(this);
        GradientDrawable tr = new GradientDrawable();
        tr.setCornerRadius(dp(14));
        track.setBackground(tr);
        View knob = new View(this);
        GradientDrawable kb = new GradientDrawable();
        kb.setShape(GradientDrawable.OVAL);
        knob.setBackground(kb);
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.LEFT | Gravity.CENTER_VERTICAL);
        kp.leftMargin = dp(3);
        track.addView(knob, kp);
        track.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(26)));
        track.setTag(new Object[]{tr, knob, kb});
        applySwitchState(track, on, false);
        return track;
    }

    private void applySwitchState(FrameLayout track, boolean on, boolean animate) {
        if (track == null || !(track.getTag() instanceof Object[])) return;
        Object[] parts = (Object[]) track.getTag();
        GradientDrawable tr = (GradientDrawable) parts[0];
        View knob = (View) parts[1];
        GradientDrawable kb = (GradientDrawable) parts[2];
        tr.setColor(on ? (lightMode ? THEME_PRIMARY : 0xFFFAFAFA) : (lightMode ? 0x1E000000 : 0x22FFFFFF));
        kb.setColor(on ? (lightMode ? 0xFFFFFFFF : 0xFF09090B) : (lightMode ? 0xFFFFFFFF : 0xFFA1A1AA));
        float targetX = on ? dp(18) : 0f;
        knob.animate().cancel();
        if (animate) {
            knob.animate().translationX(targetX).setDuration(210L)
                .setInterpolator(new android.view.animation.PathInterpolator(0.34f, 1.45f, 0.64f, 1f)).start();
        } else {
            knob.setTranslationX(targetX);
        }
    }

    private View settingsHairline() {
        View v = new View(this);
        v.setBackgroundColor(lightMode ? 0x12000000 : 0x16FFFFFF);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f))));
        return v;
    }

    private LinearLayout settingsActionRow(String title, String subtitle, String rightMeta, final Runnable onTap) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(15), 0, dp(15));
        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.addView(text(title, 15f, INK, true));
        if (!empty(subtitle)) txt.addView(text(subtitle, 12.5f, MUTED, false));
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!empty(rightMeta)) {
            TextView rm = text(rightMeta, 13f, MUTED, false);
            rm.setPadding(0, 0, dp(8), 0);
            row.addView(rm);
        }
        row.addView(text("›", 19f, FAINT, false));
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                hasSourceRect = v.getGlobalVisibleRect(lastSourceRect);
                onTap.run();
            }
        });
        return row;
    }

    private void renderSourcesTab() { renderSourcesTab(true); }

    private void renderSourcesTab(boolean animateStagger) {
        if (sourcesBody == null) return;
        sourcesBody.removeAllViews();

        // ---- Appearance & GI Atmosphere (Black GI + 5 Colored GI + Light GI Swatches) ----
        sourcesBody.addView(settingsHairline());
        LinearLayout themeCol = new LinearLayout(this);
        themeCol.setOrientation(LinearLayout.VERTICAL);
        themeCol.setPadding(0, dp(14), 0, dp(14));
        themeCol.addView(text("Appearance & GI Atmosphere", 15f, INK, true));
        TextView themeSub = text(currentThemeDesc(), 12.5f, THEME_PRIMARY, true);
        LinearLayout.LayoutParams tslp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tslp.topMargin = dp(2); tslp.bottomMargin = dp(12);
        themeCol.addView(themeSub, tslp);

        // Theme Live-Preview Wireframe Cards (7 GI Themes)
        HorizontalScrollView swScroll = new HorizontalScrollView(this);
        swScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout swRow = new LinearLayout(this);
        swRow.setOrientation(LinearLayout.HORIZONTAL);
        swRow.setPadding(dp(2), dp(2), dp(2), dp(2));
        for (int ti = 0; ti < GI_THEMES.length; ti++) {
            final String tKey = GI_THEMES[ti][0];
            final String tShort = GI_THEMES[ti][1];
            final boolean isSel = tKey.equals(themeId);
            int[] swCols;
            if ("abyss_gi".equals(tKey))        swCols = new int[]{0xFF000000, 0xFF09090B, 0xFF52525B};
            else if ("black_gi".equals(tKey))   swCols = new int[]{0xFF000000, 0xFF27272A, 0xFFD4D4D8};
            else if ("emerald_gi".equals(tKey)) swCols = new int[]{0xFF02120D, 0xFF059669, 0xFF6EE7B7};
            else if ("amber_gi".equals(tKey))   swCols = new int[]{0xFF140B03, 0xFFD97706, 0xFFFDE68A};
            else if ("crimson_gi".equals(tKey)) swCols = new int[]{0xFF16050B, 0xFFE11D48, 0xFFFDA4AF};
            else if ("violet_gi".equals(tKey))  swCols = new int[]{0xFF0D061A, 0xFF7C3AED, 0xFFD8B4FE};
            else if ("light_gi".equals(tKey))   swCols = new int[]{0xFFFAF9F6, 0xFFCBD5E1, 0xFF93C5FD};
            else                                swCols = new int[]{0xFF060B1A, 0xFF4F46E5, 0xFFA5B4FC};

            CustomUiViews.ThemePreviewCardView card = new CustomUiViews.ThemePreviewCardView(
                this, tKey, tShort, swCols, isSel, lightMode);
            attachPressSpring(card);
            card.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (tKey.equals(themeId)) return;
                    haptics.tick(v);
                    FlipAnimator.pop(v);
                    selectTheme(tKey);
                }
            });
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(74), dp(92));
            ilp.rightMargin = dp(10);
            swRow.addView(card, ilp);
        }
        swScroll.addView(swRow);
        themeCol.addView(swScroll);
        sourcesBody.addView(themeCol);
        sourcesBody.addView(settingsHairline());

        // ---- Editorial Action Rows (Daily 15 Triage + Skills & Profile) ----
        sourcesBody.addView(settingsActionRow("Daily 15 Triage", "Rapid swipe queue of your top 15 fresh matches", null, new Runnable() {
            public void run() { openDailyTriage(0, new HashSet<String>()); }
        }));
        sourcesBody.addView(settingsHairline());
        sourcesBody.addView(settingsActionRow("Skills & Profile", "SWE since " + userStartYear + " (" + userYoe() + " yrs) · " + skillsList.size() + " tracked skills", null, new Runnable() {
            public void run() { showSkillsStudio(true); }
        }));
        sourcesBody.addView(settingsHairline());

        // ---- Fresh High-Match Background Alerts Toggle (ChatGPT Minimalist Switch) ----
        LinearLayout alertRow = new LinearLayout(this);
        alertRow.setOrientation(LinearLayout.HORIZONTAL);
        alertRow.setGravity(Gravity.CENTER_VERTICAL);
        alertRow.setPadding(0, dp(15), 0, dp(15));
        LinearLayout aTxt = new LinearLayout(this);
        aTxt.setOrientation(LinearLayout.VERTICAL);
        aTxt.addView(text("Fresh Role Alerts", 15f, INK, true));
        aTxt.addView(text("Hourly background scan for high-match US SWE roles", 12.5f, MUTED, false));
        alertRow.addView(aTxt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final FrameLayout alertSw = minimalistSwitch(alertsEnabled);
        alertRow.addView(alertSw);
        alertRow.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                alertsEnabled = !alertsEnabled;
                prefs.edit().putBoolean("alertsEnabled", alertsEnabled).apply();
                if (alertsEnabled && Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 701);
                }
                RadarAlertJobService.schedule(MainActivity.this, alertsEnabled);
                applySwitchState(alertSw, alertsEnabled, true);
            }
        });
        sourcesBody.addView(alertRow);
        sourcesBody.addView(settingsHairline());

        // ---- Desktop / Web Two-Way Sync Status Strip + Collapsible Endpoint ----
        LinearLayout syncStrip = new LinearLayout(this);
        syncStrip.setOrientation(LinearLayout.HORIZONTAL);
        syncStrip.setGravity(Gravity.CENTER_VERTICAL);
        syncStrip.setPadding(0, dp(16), 0, dp(10));

        View syncDot = new View(this);
        GradientDrawable sDbg = new GradientDrawable();
        sDbg.setShape(GradientDrawable.OVAL);
        sDbg.setColor(colEmerald());
        syncDot.setBackground(sDbg);
        LinearLayout.LayoutParams sdLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        sdLp.rightMargin = dp(10);
        syncStrip.addView(syncDot, sdLp);

        LinearLayout syncMeta = new LinearLayout(this);
        syncMeta.setOrientation(LinearLayout.VERTICAL);
        syncMeta.addView(text("Web Terminal Sync", 15f, INK, true));
        TextView syncStat = text(lastSyncLabel + " · " + syncServerUrl, 12f, MUTED, false);
        syncStat.setSingleLine(true);
        syncStat.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        syncMeta.addView(syncStat);
        syncStrip.addView(syncMeta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView syncNowBtn = text("Sync Now", 12.5f, INK, true);
        syncNowBtn.setGravity(Gravity.CENTER);
        syncNowBtn.setPadding(dp(14), dp(8), dp(14), dp(8));
        syncNowBtn.setBackground(litCapsule(false));
        attachPressSpring(syncNowBtn);
        syncNowBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                syncWithWebAsync();
                showUndo("Syncing with Web Terminal…", null);
            }
        });
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.leftMargin = dp(10);
        syncStrip.addView(syncNowBtn, sbLp);
        sourcesBody.addView(syncStrip);

        LinearLayout endpointDrawerBody = new LinearLayout(this);
        endpointDrawerBody.setOrientation(LinearLayout.VERTICAL);
        LinearLayout endpointRow = new LinearLayout(this);
        endpointRow.setOrientation(LinearLayout.HORIZONTAL);
        endpointRow.setGravity(Gravity.CENTER_VERTICAL);
        final EditText syncInput = new EditText(this);
        syncInput.setText(syncServerUrl);
        syncInput.setHint("http://192.168.x.x:4321");
        syncInput.setSingleLine(true);
        syncInput.setTextColor(INK);
        syncInput.setHintTextColor(FAINT);
        syncInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        syncInput.setPadding(dp(12), 0, dp(12), 0);
        syncInput.setBackground(matteBox(false, dp(10)));
        endpointRow.addView(syncInput, new LinearLayout.LayoutParams(0, dp(42), 1f));

        TextView saveUrlBtn = text("Save", 13f, INK, true);
        saveUrlBtn.setGravity(Gravity.CENTER);
        saveUrlBtn.setPadding(dp(16), 0, dp(16), 0);
        saveUrlBtn.setBackground(litCapsule(false));
        attachPressSpring(saveUrlBtn);
        saveUrlBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                String u = syncInput.getText().toString().trim();
                if (u.startsWith("http://") || u.startsWith("https://")) {
                    syncServerUrl = u.replaceAll("/+$", "");
                    prefs.edit().putString("syncServerUrl", syncServerUrl).apply();
                    syncWithWebAsync();
                    renderSourcesTab(false);
                    showUndo("Saved & syncing endpoint", null);
                } else {
                    showUndo("Use http:// or https:// endpoint URL", null);
                }
            }
        });
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
        svLp.leftMargin = dp(8);
        endpointRow.addView(saveUrlBtn, svLp);
        endpointDrawerBody.addView(endpointRow);
        sourcesBody.addView(collapsibleDrawer("Configure Web Terminal Endpoint", endpointDrawerBody, false));

        // ---- Index Health Meter + Grouped Collapsible Source Drawers ----
        List<Source> all = allSourcesIncludingDisabled();
        List<Source> coreSources = new ArrayList<>();
        List<Source> entSources = new ArrayList<>();
        List<Source> customSources = new ArrayList<>();
        int activeFeeds = 0, pausedFeeds = 0;
        for (Source s : all) {
            if (!disabledSources.contains(s.id)) activeFeeds++;
            else pausedFeeds++;
            if (s.id.startsWith("custom:")) customSources.add(s);
            else if ("desktop_mega".equals(s.id) || "aggregators".equals(s.id) || "remote_first".equals(s.id)
                || "hn".equals(s.id) || "bounties".equals(s.id) || "github".equals(s.id)) {
                coreSources.add(s);
            } else {
                entSources.add(s);
            }
        }

        LinearLayout healthHdr = new LinearLayout(this);
        healthHdr.setOrientation(LinearLayout.HORIZONTAL);
        healthHdr.setGravity(Gravity.CENTER_VERTICAL);
        healthHdr.addView(sectionLabel("LIVE INDEX HEALTH"), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView healthStat = text(activeFeeds + " active · " + allLeads.size() + " roles", 11.5f, colEmerald(), true);
        healthStat.setFontFeatureSettings("tnum");
        healthHdr.addView(healthStat);
        LinearLayout.LayoutParams hhLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hhLp.topMargin = dp(18); hhLp.bottomMargin = dp(6);
        sourcesBody.addView(healthHdr, hhLp);

        InsightsChartViews.ProportionSplitBarView healthBar = new InsightsChartViews.ProportionSplitBarView(
            this,
            new float[]{Math.max(1, activeFeeds), Math.max(0.01f, pausedFeeds)},
            new String[]{activeFeeds + " Active Sources", pausedFeeds + " Paused"},
            new int[]{colEmerald(), lightMode ? 0x330F172A : 0x33FFFFFF},
            lightMode);
        LinearLayout.LayoutParams hbLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34));
        hbLp.bottomMargin = dp(10);
        sourcesBody.addView(healthBar, hbLp);

        LinearLayout coreCol = new LinearLayout(this);
        coreCol.setOrientation(LinearLayout.VERTICAL);
        for (Source s : coreSources) {
            coreCol.addView(sourceRow(s));
            coreCol.addView(settingsHairline());
        }
        sourcesBody.addView(collapsibleDrawer("Core Mega-Index, Remote & Bounties (" + coreSources.size() + ")", coreCol, true));

        LinearLayout entCol = new LinearLayout(this);
        entCol.setOrientation(LinearLayout.VERTICAL);
        for (Source s : entSources) {
            entCol.addView(sourceRow(s));
            entCol.addView(settingsHairline());
        }
        sourcesBody.addView(collapsibleDrawer("Big Tech & Enterprise ATS Boards (" + entSources.size() + ")", entCol, false));

        LinearLayout customCol = new LinearLayout(this);
        customCol.setOrientation(LinearLayout.VERTICAL);
        for (Source s : customSources) {
            customCol.addView(sourceRow(s));
            customCol.addView(settingsHairline());
        }
        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        arp.topMargin = dp(8);
        customCol.addView(addRow, arp);
        final EditText feedInput = new EditText(this);
        feedInput.setHint("https://example.com/feed.xml");
        feedInput.setSingleLine(true);
        feedInput.setTextColor(INK);
        feedInput.setHintTextColor(FAINT);
        feedInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        feedInput.setPadding(dp(12), 0, dp(12), 0);
        feedInput.setBackground(matteBox(false, dp(10)));
        addRow.addView(feedInput, new LinearLayout.LayoutParams(0, dp(44), 1f));
        TextView addBtn = text("Add", 13.5f, INK, true);
        addBtn.setGravity(Gravity.CENTER);
        addBtn.setPadding(dp(18), 0, dp(18), 0);
        addBtn.setBackground(litCapsule(false));
        attachPressSpring(addBtn);
        LinearLayout.LayoutParams abp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(44));
        abp.leftMargin = dp(8);
        addRow.addView(addBtn, abp);
        addBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                String url = feedInput.getText().toString().trim();
                if (url.startsWith("https://") && !customFeeds.contains(url)) {
                    customFeeds.add(url);
                    prefs.edit().putStringSet("customFeeds", new HashSet<>(customFeeds)).apply();
                    feedInput.setText("");
                    renderSourcesTab();
                    showUndo("Added custom feed", null);
                } else if (!url.isEmpty()) {
                    showUndo("Use a valid https:// feed URL", null);
                }
            }
        });
        sourcesBody.addView(collapsibleDrawer("Custom RSS / Atom Feeds (" + customSources.size() + ")", customCol, false));
        if (animateStagger) FlipAnimator.staggerChildren(sourcesBody, 16L, dp(12));
    }

    private View sourceRow(final Source s) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(13), 0, dp(13));
        row.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final boolean enabled = !disabledSources.contains(s.id);
        final String st = sourceStatus.get(s.id);
        final boolean isErr = "error".equals(st);

        final View dot = new View(this);
        final GradientDrawable dbg = new GradientDrawable();
        dbg.setShape(GradientDrawable.OVAL);
        dbg.setColor(!enabled ? FAINT : (isErr ? CORAL : EMERALD));
        dot.setBackground(dbg);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(7), dp(7));
        dotLp.rightMargin = dp(12);
        row.addView(dot, dotLp);

        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        row.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView sLblV = text(s.label, 14.5f, enabled ? INK : MUTED, true);
        txt.addView(sLblV);
        txt.addView(text(st == null ? s.kind.toUpperCase(Locale.US) : (s.kind.toUpperCase(Locale.US) + " · " + st),
            11.5f, isErr ? CORAL : MUTED, false));

        final FrameLayout sw = minimalistSwitch(enabled);
        row.addView(sw);
        row.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                boolean nowEnabled;
                if (disabledSources.contains(s.id)) { disabledSources.remove(s.id); nowEnabled = true; }
                else { disabledSources.add(s.id); nowEnabled = false; }
                prefs.edit().putStringSet("disabledSources", new HashSet<>(disabledSources)).apply();
                dbg.setColor(!nowEnabled ? FAINT : (isErr ? CORAL : EMERALD));
                sLblV.setTextColor(nowEnabled ? INK : MUTED);
                applySwitchState(sw, nowEnabled, true);
            }
        });

        if (s.id.startsWith("custom:")) {
            View del = iconButton("trash", CORAL, PANEL_2);
            del.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.dismissThud(v);
                    customFeeds.remove(s.id.substring("custom:".length()));
                    prefs.edit().putStringSet("customFeeds", new HashSet<>(customFeeds)).apply();
                    renderSourcesTab();
                }
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(38), dp(34));
            dlp.leftMargin = dp(6);
            row.addView(del, dlp);
        }
        return row;
    }

    private List<Source> allSourcesIncludingDisabled() {
        return buildSources(true);
    }

    // ---------------------------------------------------- skills studio ----

    private void showSkillsStudio(boolean animate) {
        if (skillsOverlay == null) return;
        skillsOverlay.removeAllViews();
        skillsOverlay.setVisibility(View.VISIBLE);
        animateSpatialDepth(1f, 280L);
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        skillsOverlay.setBackgroundColor(sheetScrimColor());
        if (animate) {
            skillsOverlay.setAlpha(0f);
            skillsOverlay.animate().alpha(1f).setDuration(180).start();
        } else {
            skillsOverlay.setAlpha(1f);
        }

        final float sheetRadius = dp(22);
        final LinearLayout sheet = new LinearLayout(this);
        activeSkillsSheet = sheet;
        sheet.setOrientation(LinearLayout.VERTICAL);
        final GradientDrawable sGlass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, modalSheetGlassColors());
        sGlass.setCornerRadii(new float[]{sheetRadius, sheetRadius, sheetRadius, sheetRadius, 0, 0, 0, 0});
        sGlass.setStroke(Math.max(1, dp(0.95f)), lightMode ? 0x380F172A : Art.alpha(THEME_PRIMARY, 0x48));
        sheet.setBackground(sGlass);
        sheet.setPadding(dp(20) + insetLeft, dp(12), dp(20) + insetRight, insetBottom + dp(18));
        sheet.setClickable(true);
        sheet.setElevation(dp(24));
        FrameLayout.LayoutParams sLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        sLp.topMargin = dp(72) + insetTop;
        skillsOverlay.addView(sheet, sLp);
        if (animate) {
            FlipAnimator.sheetIn(sheet, dp(180), 280L);
        }

        View grab = new View(this);
        GradientDrawable gBg = new GradientDrawable();
        gBg.setCornerRadius(dp(99));
        gBg.setColor(lightMode ? 0x33000000 : 0x3CFFFFFF);
        grab.setBackground(gBg);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(40), dp(4));
        glp.gravity = Gravity.CENTER_HORIZONTAL;
        glp.bottomMargin = dp(12);
        sheet.addView(grab, glp);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        final TextView headTitle = text("Skills & Profile (" + skillsList.size() + ")", 20, INK, true);
        head.addView(headTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView resetBtn = text("Reset", 13, CORAL, true);
        resetBtn.setPadding(dp(10), dp(6), dp(4), dp(6));
        head.addView(resetBtn);
        sheet.addView(head);

        // Experience Calibration (Start Year Selector)
        TextView yoeLbl = sectionLabel("EXPERIENCE CALIBRATION (STARTED SWE)");
        LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ylp.topMargin = dp(12); ylp.bottomMargin = dp(6);
        sheet.addView(yoeLbl, ylp);
        sheet.addView(filterPillGrid(new String[][]{
            {"2018", "2018"}, {"2019", "2019"}, {"2020", "2020"}, {"2021", "2021"}, {"2022", "2022"}, {"2023", "2023"}
        }, String.valueOf(userStartYear), new java.util.function.Consumer<String>() {
            public void accept(String k) {
                userStartYear = Integer.parseInt(k);
                prefs.edit().putInt("userStartYear", userStartYear).apply();
                insightsCacheKey = "";
                rescoreAndRender();
                if ("sources".equals(activeTab)) renderSourcesTab(false);
            }
        }));

        LinearLayout addRow = new LinearLayout(this);
        addRow.setOrientation(LinearLayout.HORIZONTAL);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams arp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(42));
        arp.topMargin = dp(14);
        sheet.addView(addRow, arp);

        final EditText input = new EditText(this);
        input.setHint("Add skill (e.g. rust, webgpu, next.js)…");
        input.setSingleLine(true);
        input.setTextColor(INK);
        input.setHintTextColor(FAINT);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        input.setPadding(dp(12), 0, dp(12), 0);
        input.setBackground(litCapsule(false));
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        addRow.addView(input, new LinearLayout.LayoutParams(0, dp(42), 1f));

        TextView addBtn = text("Add", 13.5f, INK, true);
        addBtn.setGravity(Gravity.CENTER);
        addBtn.setPadding(dp(18), 0, dp(18), 0);
        addBtn.setBackground(litCapsule(false));
        attachPressSpring(addBtn);
        LinearLayout.LayoutParams abp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42));
        abp.leftMargin = dp(8);
        addRow.addView(addBtn, abp);

        TextView activeLbl = sectionLabel("TRACKED SKILLS (TAP TO REMOVE)");
        LinearLayout.LayoutParams allp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        allp.topMargin = dp(16);
        sheet.addView(activeLbl, allp);

        ScrollView chipsSv = new ScrollView(this);
        chipsSv.setVerticalScrollBarEnabled(false);
        final LinearLayout chipsCol = new LinearLayout(this);
        chipsCol.setOrientation(LinearLayout.VERTICAL);
        chipsSv.addView(chipsCol);
        LinearLayout.LayoutParams csvLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(148));
        csvLp.topMargin = dp(8);
        sheet.addView(chipsSv, csvLp);

        final Runnable[] rebuildSkillChips = new Runnable[1];
        rebuildSkillChips[0] = new Runnable() {
            public void run() {
                java.util.Map<String, android.graphics.Rect> first = FlipAnimator.captureKeyedBoundsDeep(chipsCol);
                headTitle.setText("Skills & Profile (" + skillsList.size() + ")");
                chipsCol.removeAllViews();
                LinearLayout curRow = null;
                int rowChars = 0;
                for (final String s : new ArrayList<>(skillsList)) {
                    if (curRow == null || rowChars + s.length() > 30) {
                        curRow = new LinearLayout(MainActivity.this);
                        curRow.setOrientation(LinearLayout.HORIZONTAL);
                        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                        rlp.bottomMargin = dp(7);
                        chipsCol.addView(curRow, rlp);
                        rowChars = 0;
                    }
                    LinearLayout chip = new LinearLayout(MainActivity.this);
                    FlipAnimator.setKey(chip, "skill:" + s);
                    chip.setOrientation(LinearLayout.HORIZONTAL);
                    chip.setGravity(Gravity.CENTER_VERTICAL);
                    chip.setPadding(dp(11), dp(6), dp(9), dp(6));
                    chip.setBackground(matteChip());
                    chip.addView(text(s, 12, INK, false));
                    ImageView x = icon("close", MUTED, dp(11));
                    LinearLayout.LayoutParams xp = new LinearLayout.LayoutParams(dp(11), dp(11));
                    xp.leftMargin = dp(6);
                    chip.addView(x, xp);
                    chip.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            haptics.tick(v);
                            skillsList.remove(s);
                            saveSkills();
                            rescoreAndRender();
                            rebuildSkillChips[0].run();
                        }
                    });
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    clp.rightMargin = dp(7);
                    curRow.addView(chip, clp);
                    rowChars += s.length() + 4;
                }
                if (!first.isEmpty()) FlipAnimator.playKeyedFlipDeep(chipsCol, first, 240L);
            }
        };
        rebuildSkillChips[0].run();

        resetBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                skillsList.clear();
                for (String s : DEFAULT_SKILLS.split(",")) skillsList.add(s.trim());
                saveSkills();
                rescoreAndRender();
                rebuildSkillChips[0].run();
            }
        });
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView v, int actionId, KeyEvent e) {
                addSkill(input.getText().toString());
                input.setText("");
                rebuildSkillChips[0].run();
                return true;
            }
        });
        addBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                addSkill(input.getText().toString());
                input.setText("");
                rebuildSkillChips[0].run();
            }
        });

        TextView resLbl = sectionLabel("MY RESUME (KEYWORD GAP ANALYZER)");
        LinearLayout.LayoutParams rlp2 = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp2.topMargin = dp(12);
        sheet.addView(resLbl, rlp2);

        final EditText resumeInput = new EditText(this);
        resumeInput.setHint("Paste resume skills/text to spot missing keywords on every job…");
        resumeInput.setText(resumeText);
        resumeInput.setTextColor(INK);
        resumeInput.setHintTextColor(FAINT);
        resumeInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        resumeInput.setMinLines(2);
        resumeInput.setMaxLines(3);
        resumeInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        resumeInput.setBackground(matteBox(false, dp(10)));
        LinearLayout.LayoutParams rBoxLp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rBoxLp.topMargin = dp(6);
        sheet.addView(resumeInput, rBoxLp);

        TextView done = text("Done", 14.5f, ON_INK, true);
        done.setGravity(Gravity.CENTER);
        done.setPadding(dp(20), dp(13), dp(20), dp(13));
        done.setBackground(litCapsule(true));
        attachPressSpring(done);
        done.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                confirmTap(v);
                resumeText = resumeInput.getText().toString().trim();
                prefs.edit().putString("resumeText", resumeText).apply();
                closeSkillsStudio();
            }
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dlp.topMargin = dp(14);
        sheet.addView(done, dlp);
    }

    private void closeSkillsStudio() {
        if (skillsOverlay == null || skillsOverlay.getVisibility() != View.VISIBLE) return;
        hideKeyboard(skillsOverlay);
        hideKeyboard(rootShell);
        if (activeSkillsSheet != null) {
            FlipAnimator.sheetOut(activeSkillsSheet, dp(150), 200L, null);
            activeSkillsSheet = null;
        }
        skillsOverlay.animate().alpha(0f).setDuration(200L)
            .withEndAction(new Runnable() {
                public void run() {
                    skillsOverlay.setVisibility(View.GONE);
                    skillsOverlay.removeAllViews();
                    if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.VISIBLE);
                    if (detailOverlay == null || detailOverlay.getVisibility() != View.VISIBLE) animateSpatialDepth(0f, 220L);
                }
            }).start();
    }

    // ---------------------------------------------------- filters sheet ----

    private boolean filtersDirty = false;

    private void showFilters() { showFilters(true); }

    private View filterPillGrid(final String[][] options, final String activeKey, final java.util.function.Consumer<String> onPick) {
        final FrameLayout host = new FrameLayout(this);
        host.setBackground(matteBox(false, dp(10)));
        host.setPadding(dp(3), dp(3), dp(3), dp(3));

        final FrameLayout inner = new FrameLayout(this);
        host.addView(inner, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final View pillThumb = new View(this);
        GradientDrawable ptBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            lightMode ? new int[]{0x200F172A, 0x140F172A} : new int[]{0x26FFFFFF, 0x18FFFFFF});
        ptBg.setCornerRadius(dp(7));
        ptBg.setStroke(Math.max(1, dp(0.75f)), lightMode ? 0x240F172A : 0x30FFFFFF);
        pillThumb.setBackground(ptBg);
        inner.addView(pillThumb, new FrameLayout.LayoutParams(dp(48), dp(36), Gravity.LEFT | Gravity.TOP));

        final LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        inner.addView(row, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            final String k = options[i][0];
            boolean on = k.equals(activeKey);
            final TextView tv = text(options[i][1], 12.5f, on ? INK : MUTED, on);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(6), dp(9), dp(6), dp(9));
            tv.setBackgroundColor(Color.TRANSPARENT);
            if (on) {
                row.post(new Runnable() {
                    public void run() {
                        int h = tv.getHeight();
                        if (h > 0 && pillThumb.getLayoutParams().height != h) {
                            pillThumb.getLayoutParams().height = h;
                            pillThumb.requestLayout();
                        }
                        FlipAnimator.slideThumb(pillThumb, tv, 0, false);
                    }
                });
            }
            tv.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    for (int j = 0; j < row.getChildCount(); j++) {
                        View c = row.getChildAt(j);
                        if (!(c instanceof TextView)) continue;
                        TextView ctv = (TextView) c;
                        boolean cOn = (j == idx);
                        ctv.setTextColor(cOn ? INK : MUTED);
                        ctv.setTypeface(null, cOn ? Typeface.BOLD : Typeface.NORMAL);
                    }
                    FlipAnimator.slideThumb(pillThumb, v, 0, true);
                    onPick.accept(k);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = dp(2);
            row.addView(tv, lp);
        }
        return host;
    }

    private void showFilters(boolean animate) {
        if (filtersOverlay == null) return;
        filtersDirty = false;
        filtersOverlay.removeAllViews();
        filtersOverlay.setVisibility(View.VISIBLE);
        filtersOverlay.setElevation(dp(42));
        animateSpatialDepth(1f, 280L);
        filtersOverlay.setBackgroundColor(sheetScrimColor());
        filtersOverlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeFilters(); } });
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);

        // Edge-to-edge flush bottom architectural sheet (compact hug-content bottom sheet revealing blurred backdrop)
        final float sheetRadius = dp(22);
        final FrameLayout focusSheet = new FrameLayout(this);
        activeFiltersSheet = focusSheet;
        focusSheet.setClickable(true);
        focusSheet.setElevation(dp(24));
        focusSheet.setPadding(insetLeft, 0, insetRight, insetBottom + dp(10));
        FrameLayout.LayoutParams fLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        fLp.topMargin = dp(110) + insetTop;
        filtersOverlay.addView(focusSheet, fLp);

        GradientDrawable fGlass = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, modalSheetGlassColors());
        fGlass.setCornerRadii(new float[]{sheetRadius, sheetRadius, sheetRadius, sheetRadius, 0, 0, 0, 0});
        fGlass.setStroke(Math.max(1, dp(0.8f)), lightMode ? 0x260F172A : 0x28FFFFFF);
        focusSheet.setBackground(fGlass);

        final LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(18), dp(10), dp(18), dp(16));
        focusSheet.addView(shell, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Drag Handle Pill
        View handle = new View(this);
        GradientDrawable hBg = new GradientDrawable();
        hBg.setCornerRadius(dp(99));
        hBg.setColor(lightMode ? 0x33000000 : 0x3CFFFFFF);
        handle.setBackground(hBg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(dp(40), dp(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL; hlp.bottomMargin = dp(12);
        shell.addView(handle, hlp);

        // Header + Reset
        LinearLayout hdr = new LinearLayout(this);
        hdr.setOrientation(LinearLayout.HORIZONTAL);
        hdr.setGravity(Gravity.CENTER_VERTICAL);
        hdr.addView(text("Filters & Sort", 21, INK, true), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView resetBtn = text("Reset", 13, CORAL, true);
        resetBtn.setPadding(dp(10), dp(6), dp(6), dp(6));
        hdr.addView(resetBtn);
        shell.addView(hdr);

        final ScrollView fSv = new ScrollView(this);
        fSv.setVerticalScrollBarEnabled(false);
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(8), 0, dp(14));
        fSv.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shell.addView(fSv, svLp);

        // Live Matching Count Primary CTA
        final TextView applyBtn = button("Show " + countMatchingFeed() + " Matching " + ("bounty".equals(filter) ? "Bounties" : "Roles"), true);
        applyBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { confirmTap(v); closeFilters(); }
        });
        LinearLayout.LayoutParams apLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        apLp.topMargin = dp(8);
        shell.addView(applyBtn, apLp);

        final Runnable updateMatchCount = new Runnable() {
            public void run() {
                filtersDirty = true;
                insightsCacheKey = "";
                saveFilters();
                applyBtn.setText("Show " + countMatchingFeed() + " Matching " + ("bounty".equals(filter) ? "Bounties" : "Roles"));
                FlipAnimator.pop(applyBtn);
            }
        };

        final Runnable[] rebuildFiltersBody = new Runnable[1];
        rebuildFiltersBody[0] = new Runnable() {
            public void run() {
                body.removeAllViews();

                // 1. Experience Level (compact horizontal strip)
                TextView lvLbl = sectionLabel("EXPERIENCE LEVEL");
                LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp3.topMargin = dp(4); lp3.bottomMargin = dp(8);
                body.addView(lvLbl, lp3);
                body.addView(filterPillGrid(new String[][]{
                    {"all", "All"}, {"regular", "Regular"}, {"senior", "Senior"}, {"staff", "Staff+"}
                }, levelFilter, new java.util.function.Consumer<String>() {
                    public void accept(String k) {
                        levelFilter = k;
                        updateMatchCount.run();
                    }
                }));

                // 2. Date Posted
                TextView dpLbl = sectionLabel("DATE POSTED");
                LinearLayout.LayoutParams lpDp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lpDp.topMargin = dp(18); lpDp.bottomMargin = dp(8);
                body.addView(dpLbl, lpDp);
                body.addView(filterPillGrid(new String[][]{
                    {"0", "Any"}, {"1", "24h"}, {"3", "3d"}, {"7", "7d"}, {"14", "14d"}, {"30", "30d"}
                }, String.valueOf(maxAgeDays), new java.util.function.Consumer<String>() {
                    public void accept(String k) {
                        maxAgeDays = Integer.parseInt(k);
                        updateMatchCount.run();
                    }
                }));

                // 3. Minimum Base Pay
                TextView mpLbl = sectionLabel("MINIMUM BASE");
                LinearLayout.LayoutParams lp4 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp4.topMargin = dp(18); lp4.bottomMargin = dp(8);
                body.addView(mpLbl, lp4);
                body.addView(filterPillGrid(new String[][]{
                    {"0", "Any"}, {"150000", "$150k+"}, {"200000", "$200k+"}, {"250000", "$250k+"}
                }, String.valueOf(minPayFilter), new java.util.function.Consumer<String>() {
                    public void accept(String k) {
                        minPayFilter = Integer.parseInt(k);
                        updateMatchCount.run();
                    }
                }));

                // 4. Calm Toggle Rows with Zero-Rebuild Smooth In-Place Knob Transitions
                final LinearLayout listWrap = new LinearLayout(MainActivity.this);
                listWrap.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams lwLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lwLp.topMargin = dp(18);
                Object[][] toggles = {
                    {"Remote Only", remoteOnlyFilter, new Runnable() { public void run() { remoteOnlyFilter = !remoteOnlyFilter; } }},
                    {"US Only", usOnlyFilter, new Runnable() { public void run() { usOnlyFilter = !usOnlyFilter; } }},
                    {"Core SWE Titles Only", coreSweOnly, new Runnable() { public void run() { coreSweOnly = !coreSweOnly; } }},
                    {"Exclude Bounties", excludeBounties, new Runnable() { public void run() { excludeBounties = !excludeBounties; } }},
                    {"Hide Viewed (" + seen.size() + ")", hideSeen, new Runnable() { public void run() { hideSeen = !hideSeen; } }},
                    {"Group by Company", groupByCompany, new Runnable() { public void run() { groupByCompany = !groupByCompany; } }}
                };
                for (int i = 0; i < toggles.length; i++) {
                    final String lbl = (String) toggles[i][0];
                    final boolean[] stateRef = new boolean[]{(Boolean) toggles[i][1]};
                    final Runnable act = (Runnable) toggles[i][2];
                    LinearLayout row = new LinearLayout(MainActivity.this);
                    row.setOrientation(LinearLayout.HORIZONTAL);
                    row.setGravity(Gravity.CENTER_VERTICAL);
                    row.setPadding(dp(4), dp(13), dp(4), dp(13));
                    TextView tv = text(lbl, 15f, INK, false);
                    row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                    final FrameLayout sw = new FrameLayout(MainActivity.this);
                    final GradientDrawable swBg = new GradientDrawable();
                    swBg.setCornerRadius(dp(99));
                    swBg.setColor(stateRef[0] ? (lightMode ? THEME_PRIMARY : 0xFFF4F4F6) : (lightMode ? 0x22000000 : 0x22FFFFFF));
                    sw.setBackground(swBg);
                    final View knob = new View(MainActivity.this);
                    final GradientDrawable kBg = new GradientDrawable();
                    kBg.setShape(GradientDrawable.OVAL);
                    kBg.setColor(stateRef[0] ? (lightMode ? 0xFFFFFFFF : 0xFF09090B) : (lightMode ? 0xFFFFFFFF : 0xCCFFFFFF));
                    knob.setBackground(kBg);
                    knob.setTranslationX(stateRef[0] ? dp(20) : 0f);
                    FrameLayout.LayoutParams kLp = new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.LEFT | Gravity.CENTER_VERTICAL);
                    kLp.leftMargin = dp(3); kLp.rightMargin = dp(3);
                    sw.addView(knob, kLp);
                    row.addView(sw, new LinearLayout.LayoutParams(dp(44), dp(24)));

                    row.setOnClickListener(new View.OnClickListener() {
                        public void onClick(View v) {
                            haptics.tick(v);
                            act.run();
                            boolean nowOn = !stateRef[0];
                            stateRef[0] = nowOn;
                            swBg.setColor(nowOn ? (lightMode ? THEME_PRIMARY : 0xFFF4F4F6) : (lightMode ? 0x22000000 : 0x22FFFFFF));
                            kBg.setColor(nowOn ? (lightMode ? 0xFFFFFFFF : 0xFF09090B) : (lightMode ? 0xFFFFFFFF : 0xCCFFFFFF));
                            knob.animate().cancel();
                            knob.animate().translationX(nowOn ? dp(20) : 0f).setDuration(210L)
                                .setInterpolator(new android.view.animation.PathInterpolator(0.34f, 1.45f, 0.64f, 1f)).start();
                            updateMatchCount.run();
                        }
                    });
                    listWrap.addView(row);
                    if (i < toggles.length - 1) {
                        View sep = new View(MainActivity.this);
                        sep.setBackgroundColor(lightMode ? 0x10000000 : 0x12FFFFFF);
                        listWrap.addView(sep, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.6f))));
                    }
                }
                body.addView(listWrap, lwLp);
            }
        };
        resetBtn.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                filter = "foryou"; sort = "match"; levelFilter = "all"; minPayFilter = 0;
                remoteOnlyFilter = false; usOnlyFilter = false; paidOnly = false;
                bonusEquityOnly = false; freshOnly = false; coreSweOnly = true;
                excludeBounties = true; hideSeen = true; maxAgeDays = 0;
                FlipAnimator.begin(body, 220L);
                rebuildFiltersBody[0].run();
                updateMatchCount.run();
            }
        });
        rebuildFiltersBody[0].run();

        // Bulletproof Pull-Down-to-Dismiss Gesture on Filters Focus Sheet!
        final float[] fDown = {0f, 0f};
        final boolean[] fTrack = {false};
        final boolean[] fDrag = {false};
        View.OnTouchListener fTouch = new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        fDown[0] = ev.getRawX(); fDown[1] = ev.getRawY();
                        fTrack[0] = true; fDrag[0] = false;
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        if (!fTrack[0]) { fDown[0] = ev.getRawX(); fDown[1] = ev.getRawY(); fTrack[0] = true; return false; }
                        float dy = ev.getRawY() - fDown[1];
                        float dx = ev.getRawX() - fDown[0];
                        if (!fDrag[0] && dy > touchSlop * 1.8f && dy > Math.abs(dx) * 1.4f && fSv.getScrollY() <= 2) {
                            fDrag[0] = true; fDown[1] = ev.getRawY(); dy = 0f;
                        }
                        if (fDrag[0]) {
                            float ty = Math.max(0f, dy);
                            focusSheet.setTranslationY(ty);
                            float p = Math.min(1f, ty / dp(320));
                            focusSheet.setScaleX(1f - p * 0.05f);
                            focusSheet.setScaleY(1f - p * 0.05f);
                            filtersOverlay.setAlpha(1f - p * 0.45f);
                        setSpatialDepth(1f - p);
                            return true;
                        }
                        return false;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        fTrack[0] = false;
                        if (fDrag[0]) {
                            fDrag[0] = false;
                            if (focusSheet.getTranslationY() > dp(92)) {
                                haptics.tick(focusSheet);
                                closeFilters();
                            } else {
                                focusSheet.animate().translationY(0f).scaleX(1f).scaleY(1f).setDuration(200)
                                    .setInterpolator(new DecelerateInterpolator()).start();
                                filtersOverlay.animate().alpha(1f).setDuration(180).start();
                        setSpatialDepth(1f);
                            }
                            return true;
                        }
                        return false;
                }
                return false;
            }
        };
        focusSheet.setOnTouchListener(fTouch);
        fSv.setOnTouchListener(fTouch);

        if (animate) {
            filtersOverlay.setAlpha(0f);
            filtersOverlay.animate().alpha(1f).setDuration(200L).start();
            FlipAnimator.sheetIn(focusSheet, dp(180), 280L);
        } else {
            filtersOverlay.setAlpha(1f);
        }
    }

    private void saveFilters() {
        prefs.edit()
            .putString("sort", sort)
            .putInt("minPayFilter", minPayFilter)
            .putBoolean("paidOnly", paidOnly)
            .putBoolean("freshOnly", freshOnly)
            .putBoolean("hideSeen", hideSeen)
            .putBoolean("coreSweOnly", coreSweOnly)
            .putBoolean("usOnlyFilter", usOnlyFilter)
            .putBoolean("remoteOnlyFilter", remoteOnlyFilter)
            .putBoolean("bonusEquityOnly", bonusEquityOnly)
            .putBoolean("excludeBounties", excludeBounties)
            .putInt("maxAgeDays", maxAgeDays)
            .putBoolean("groupByCompany", groupByCompany)
            .putString("jobTypeFilter", jobTypeFilter)
            .putString("levelFilter", levelFilter)
            .putBoolean("hideSeniorRoles", hideSeniorRoles)
            .apply();
    }

    private void persistFilterPrefs() { saveFilters(); }

    private void setSpatialDepth(float depth01) {
        LiquidGlassEffect.applySpatialDepth(glassSceneRoot, depth01, floatingGlassNav, dp(30), lightMode);
    }

    private void animateSpatialDepth(float depth01, long durationMs) {
        LiquidGlassEffect.animateSpatialDepth(glassSceneRoot, depth01, durationMs, floatingGlassNav, dp(30), lightMode);
    }

    /** ChatGPT-2026 style floating Spatial Glass Action Sheet (replaces all stock AlertDialogs). */
    private void showSpatialActionSheet(String title, final String[] items, int selectedIdx, final java.util.function.Consumer<Integer> onPick) {
        if (filtersOverlay == null || items == null || items.length == 0) return;
        filtersOverlay.removeAllViews();
        filtersOverlay.setVisibility(View.VISIBLE);
        filtersOverlay.setElevation(dp(44));
        filtersOverlay.setBackgroundColor(sheetScrimColor());
        filtersOverlay.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { closeFilters(); } });
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        animateSpatialDepth(1f, 260L);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setTag("action");
        activeFiltersSheet = sheet;
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        sheet.setPadding(dp(20) + insetLeft, dp(12), dp(20) + insetRight, dp(22) + insetBottom);
        GradientDrawable sbg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, modalSheetGlassColors());
        float sRad = dp(22);
        sbg.setCornerRadii(new float[]{sRad, sRad, sRad, sRad, 0, 0, 0, 0});
        sbg.setStroke(Math.max(1, dp(0.8f)), lightMode ? 0x33000000 : Art.alpha(THEME_PRIMARY, 0x2E));
        sheet.setBackground(sbg);
        sheet.setElevation(dp(24));

        // Subtle glass pill handle
        View hBar = new View(this);
        hBar.setBackground(panel(lightMode ? 0x2E0F172A : 0x44E2E8F0, 0x00000000, dp(3), 0));
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(36), dp(4));
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.bottomMargin = dp(12);
        sheet.addView(hBar, hLp);

        if (!empty(title)) {
            TextView tv = text(title, 13f, MUTED, true);
            tv.setMaxLines(1);
            tv.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tLp.bottomMargin = dp(10);
            tLp.leftMargin = dp(6);
            sheet.addView(tv, tLp);
        }

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            boolean sel = (i == selectedIdx);
            TextView row = text((sel ? "✓  " : "") + items[i], 15f, sel ? ON_INK : INK, sel);
            row.setPadding(dp(16), dp(13), dp(16), dp(13));
            row.setBackground(matteBox(sel, dp(10)));
            attachPressSpring(row);
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    closeFilters();
                    if (onPick != null) onPick.accept(idx);
                }
            });
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rLp.topMargin = dp(7);
            sheet.addView(row, rLp);
        }

        FrameLayout.LayoutParams sLp = new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        filtersOverlay.addView(sheet, sLp);

        filtersOverlay.setAlpha(0f);
        filtersOverlay.animate().alpha(1f).setDuration(180).start();
        FlipAnimator.sheetIn(sheet, dp(140), 250L);
    }

    private void closeFilters() {
        if (filtersOverlay == null || filtersOverlay.getVisibility() != View.VISIBLE) return;
        hideKeyboard(rootShell);
        if (activeFiltersSheet != null) {
            FlipAnimator.sheetOut(activeFiltersSheet, dp(150), 200L, null);
            activeFiltersSheet = null;
        }
        filtersOverlay.animate().alpha(0f).setDuration(200L)
            .withEndAction(new Runnable() {
                public void run() {
                    filtersOverlay.setVisibility(View.GONE);
                    filtersOverlay.removeAllViews();
                    if (detailOverlay == null || detailOverlay.getVisibility() != View.VISIBLE) {
                        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.VISIBLE);
                        animateSpatialDepth(0f, 220L);
                    }
                    if (filtersDirty) {
                        filtersDirty = false;
                        rebuildCategoryChips();
                        render();
                    }
                }
            }).start();
    }

    private TextView sectionLabel(String s) {
        TextView t = text(s, 10, FAINT, true);
        t.setLetterSpacing(0.15f);
        return t;
    }

    // -------------------------------------------------- market insights ----

    private static final String[] INSIGHT_SKILLS = {
        "react", "typescript", "javascript", "python", "rust", "golang", "java", "node",
        "django", "flask", "sql", "postgres", "redis", "aws", "kubernetes", "docker",
        "graphql", "rest api", "llm", "machine learning", "webgpu", "c++", "ruby", "php",
        "vue", "angular", "next.js", "tailwind", "terraform", "kafka", "spark", "devops",
        "frontend", "backend", "full stack", "security"
    };
    private static Pattern[] INSIGHT_PAT;
    static {
        INSIGHT_PAT = new Pattern[INSIGHT_SKILLS.length];
        for (int i = 0; i < INSIGHT_SKILLS.length; i++) {
            String kw = INSIGHT_SKILLS[i];
            INSIGHT_PAT[i] = kw.matches(".*[^a-z0-9 ].*") ? null
                : Pattern.compile("(?<![a-z0-9])" + kw.replace(" ", "\\s+") + "(?![a-z0-9])");
        }
    }
    private boolean kwMatch(String hay, int i) {
        return INSIGHT_PAT[i] != null ? INSIGHT_PAT[i].matcher(hay).find()
            : hay.contains(INSIGHT_SKILLS[i]);
    }

    private boolean matchesCurrentFeed(Lead l) {
        if (l == null || l.nonUsdCurrency) return false;
        boolean seenFilter = "seen".equals(filter);
        if (hidden.contains(l.id) && !seenFilter) return false;
        if (hideSeen && isViewed(l) && !seenFilter && !saved.contains(l.id)) return false;
        if (seenFilter && !seen.contains(l.id)) return false;
        long staleCutoff = System.currentTimeMillis() - 60L * 24 * 3600 * 1000L;
        long weekCutoff = System.currentTimeMillis() - 7L * 24 * 3600 * 1000L;
        if ("foryou".equals(filter)) {
            if (!"gig".equals(l.type)) return false;
            if ("excluded".equals(l.roleTrack)) return false;
            if ("management".equals(l.roleLevel) || "junior".equals(l.roleLevel)) return false;
            if (!l.usExplicit && !l.isRemote) return false;
            if (isForeignLocked(l)) return false;
            if (l.postedAt > 0 && l.postedAt < staleCutoff) return false;
        } else if ("justposted".equals(filter)) {
            if (!l.isJustPosted) return false;
            if (excludeBounties && ("bounty".equals(l.type) || "oss".equals(l.type))) return false;
            if ("gig".equals(l.type) && "excluded".equals(l.roleTrack)) return false;
        } else if ("bounty".equals(filter)) {
            if (!"bounty".equals(l.type) && !"oss".equals(l.type)) return false;
        } else {
            if (excludeBounties && ("bounty".equals(l.type) || "oss".equals(l.type)) && !seenFilter) return false;
            if (!"all".equals(filter) && !seenFilter && !filter.equals(l.type)) return false;
        }
        if (l.junk && !seenFilter) return false;
        if (!empty(l.company) && l.company.equalsIgnoreCase(l.title == null ? "" : l.title.trim()) && !seenFilter) return false;
        if (coreSweOnly && l.irrelevantRole && !seenFilter) return false;
        if (coreSweOnly && "gig".equals(l.type) && "excluded".equals(l.roleTrack) && !seenFilter) return false;
        if (paidOnly && !hasPay(l)) return false;
        if (freshOnly && (l.postedAt <= 0 || l.postedAt < weekCutoff)) return false;
        if (usOnlyFilter && !l.usExplicit) return false;
        if (remoteOnlyFilter && !l.isRemote) return false;
        if (bonusEquityOnly && !hasBonusOrEquity(l)) return false;
        if (!"all".equals(levelFilter) && !levelFilter.equals(l.roleLevel)) return false;
        if (minPayFilter > 0 && l.baseMid < minPayFilter) return false;
        if (maxAgeDays > 0 && (l.postedAt <= 0 || System.currentTimeMillis() - l.postedAt > maxAgeDays * 86400000L)) return false;
        String qLower = searchQuery == null ? "" : searchQuery.trim().toLowerCase(Locale.US);
        if (!qLower.isEmpty() && !matchesSearch(l, qLower)) return false;
        return true;
    }

    private int countMatchingFeed() {
        int n = 0;
        for (Lead l : allLeads) if (matchesCurrentFeed(l)) n++;
        return n;
    }

    private List<Lead> insightPool() {
        List<Lead> pool = new ArrayList<>();
        for (Lead l : allLeads) {
            if (!matchesCurrentFeed(l)) continue;
            // Keep Bounties out of SWE salary analytics unless explicitly browsing Bounties
            if (!"bounty".equals(filter) && ("bounty".equals(l.type) || "oss".equals(l.type))) continue;
            pool.add(l);
        }
        return pool;
    }

    private void jumpToRadarSearch(String query) {
        if (searchInput != null) searchInput.setText(query);
        searchQuery = query;
        filter = "all";
        rebuildCategoryChips();
        switchTab("radar", true);
        render();
    }

    private int colSapphire() { return THEME_PRIMARY; }
    private int colIce()      { return THEME_SECONDARY; }
    private int colGold()     { return THEME_WARM; }
    private int colEmerald()  { return THEME_FRESH; }
    private int colSlate()    { return lightMode ? 0xFF94A3B8 : 0xFF475569; }

    private LinearLayout editorialSectionHeader(String title, String subtitle, final View.OnClickListener onDeepDive) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wlp.bottomMargin = dp(8);
        wrap.setLayoutParams(wlp);

        LinearLayout h = new LinearLayout(this);
        h.setOrientation(LinearLayout.HORIZONTAL);
        h.setGravity(Gravity.CENTER_VERTICAL);
        TextView tv = text(title, 16.5f, INK, true);
        tv.setLetterSpacing(-0.02f);
        h.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (onDeepDive != null) {
            TextView dd = text("Details  ›", 13f, colSapphire(), true);
            dd.setPadding(dp(10), dp(3), 0, dp(3));
            dd.setBackground(null);
            dd.setOnClickListener(onDeepDive);
            h.addView(dd);
            h.setOnClickListener(onDeepDive);
        }
        wrap.addView(h);
        if (!empty(subtitle)) {
            TextView sb = text(subtitle, 12.5f, MUTED, false);
            LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            sblp.topMargin = dp(2);
            wrap.addView(sb, sblp);
        }
        return wrap;
    }

    private View editorialDivider() {
        View sep = new View(this);
        sep.setBackgroundColor(lightMode ? 0x12000000 : 0x16FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f)));
        lp.topMargin = dp(18);
        lp.bottomMargin = dp(18);
        sep.setLayoutParams(lp);
        return sep;
    }

    private View editorialHairline() {
        View sep = new View(this);
        sep.setBackgroundColor(lightMode ? 0x10000000 : 0x14FFFFFF);
        sep.setLayoutParams(new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(0.75f))));
        return sep;
    }

    private LinearLayout editorialChevronRow(String title, String rightVal, int rightColor, final Runnable onTap) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(13), 0, dp(13));
        if (onTap != null) {
            row.setBackground(ripple(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT),
                dp(6), lightMode ? 0x12000000 : 0x18FFFFFF));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { haptics.tick(v); onTap.run(); }
            });
        }
        TextView tv = text(title, 14.5f, INK, true);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (!empty(rightVal)) {
            TextView rv = text(rightVal, 13f, rightColor != 0 ? rightColor : MUTED, true);
            rv.setFontFeatureSettings("tnum");
            LinearLayout.LayoutParams rvp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rvp.rightMargin = dp(8);
            row.addView(rv, rvp);
        }
        TextView chev = text("›", 17f, FAINT, false);
        row.addView(chev);
        return row;
    }

    /**
     * Full-Bleed Shared-Element FLIP Analytics Deep-Dive Detail Page:
     * Matches v331_detail_editorial.png 1:1 — translucent smoked-crystal glass over 108px
     * blurred live feed, frameless hairline metric ledger, and rich editorial takeaways.
     */
    private void openInsightDetail(View sourceCard, String kicker, String title, String heroMetric, String heroSub,
                                   String[][] metrics, String[] paragraphs, View extraChart, final Runnable onAction, String actionLabel) {
        if (detailOverlay == null) return;
        final android.graphics.Rect srcRect = FlipAnimator.captureRect(sourceCard);
        detailOverlay.removeAllViews();
        detailOverlay.setVisibility(View.VISIBLE);
        detailOverlay.setAlpha(1f);
        detailOverlay.setTranslationY(0f);
        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.GONE);
        animateSpatialDepth(1f, 280L);
        detailOverlay.setBackgroundColor(sheetScrimColor());

        final FrameLayout page = new FrameLayout(this);
        page.setClickable(true);
        page.setElevation(dp(26));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, fullSheetGlassColors());
        page.setBackground(bg);
        detailOverlay.addView(page, matchFrame());

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(insetLeft, insetTop + dp(8), insetRight, insetBottom);
        page.addView(shell, matchFrame());

        final Runnable dismiss = new Runnable() {
            public void run() {
                FlipAnimator.morphOutToRect(page, srcRect, 230L, new Runnable() {
                    public void run() {
                        detailOverlay.setVisibility(View.GONE);
                        detailOverlay.removeAllViews();
                        if (floatingGlassNav != null) floatingGlassNav.setVisibility(View.VISIBLE);
                        animateSpatialDepth(0f, 230L);
                    }
                });
            }
        };

        // Subtle Focus Sheet drag pill
        View pill = new View(this);
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setCornerRadius(dp(99));
        pillBg.setColor(lightMode ? 0x33000000 : 0x38FFFFFF);
        pill.setBackground(pillBg);
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(dp(38), dp(4));
        pillLp.gravity = Gravity.CENTER_HORIZONTAL;
        pillLp.bottomMargin = dp(4);
        shell.addView(pill, pillLp);

        // Clean Stacked Top Bar (no overlapping attachTopHeader blur band!)
        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(dp(18), dp(6), dp(18), dp(8));
        FrameLayout backOrb = new FrameLayout(this);
        backOrb.setClickable(true);
        backOrb.setBackground(framelessHover(8));
        backOrb.addView(icon("back", INK, dp(18)), new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        backOrb.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { tap(v); dismiss.run(); } });
        attachPressSpring(backOrb);
        topBar.addView(backOrb, new LinearLayout.LayoutParams(dp(38), dp(38)));
        TextView kV = text(kicker, 11f, colSapphire(), true);
        kV.setLetterSpacing(0.12f);
        LinearLayout.LayoutParams kLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        kLp.leftMargin = dp(14);
        topBar.addView(kV, kLp);
        shell.addView(topBar);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        final LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(22), dp(8), dp(22), dp(48));
        sv.addView(body, new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shell.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        final float[] dDown = {0f, 0f};
        final boolean[] dTrack = {false}, dDrag = {false};
        View.OnTouchListener dTouch = new View.OnTouchListener() {
            @Override public boolean onTouch(View v, MotionEvent ev) {
                switch (ev.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dDown[0] = ev.getRawX(); dDown[1] = ev.getRawY();
                        dTrack[0] = true; dDrag[0] = false;
                        return false;
                    case MotionEvent.ACTION_MOVE: {
                        if (!dTrack[0]) { dDown[0] = ev.getRawX(); dDown[1] = ev.getRawY(); dTrack[0] = true; return false; }
                        float dx = ev.getRawX() - dDown[0];
                        float dy = ev.getRawY() - dDown[1];
                        if (!dDrag[0] && dy > touchSlop * 2.0f && dy > Math.abs(dx) * 1.5f && sv.getScrollY() <= 2) {
                            dDrag[0] = true; dDown[1] = ev.getRawY(); dy = 0f;
                        }
                        if (dDrag[0]) {
                            float ty = Math.max(0f, dy);
                            page.setTranslationY(ty);
                            float p = Math.min(1f, ty / dp(340));
                            page.setScaleX(1f - p * 0.05f);
                            page.setScaleY(1f - p * 0.05f);
                            page.setAlpha(1f - p * 0.35f);
                            setSpatialDepth(1f - p);
                            return true;
                        }
                        return false;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        dTrack[0] = false;
                        if (dDrag[0]) {
                            dDrag[0] = false;
                            if (page.getTranslationY() > dp(100)) {
                                haptics.tick(page);
                                dismiss.run();
                            } else {
                                page.animate().translationY(0f).scaleX(1f).scaleY(1f).alpha(1f)
                                    .setDuration(200L).setInterpolator(new DecelerateInterpolator()).start();
                                setSpatialDepth(1f);
                            }
                            return true;
                        }
                        return false;
                }
                return false;
            }
        };
        page.setOnTouchListener(dTouch);
        sv.setOnTouchListener(dTouch);

        // Editorial Title + Hero Metric
        TextView tV = text(title, 26f, INK, true);
        tV.setLetterSpacing(-0.025f);
        tV.setLineSpacing(dp(2), 1.0f);
        body.addView(tV);

        if (!empty(heroMetric)) {
            int hmColor = heroMetric.startsWith("~$") ? colGold()
                : (heroMetric.startsWith("+$") ? colEmerald() : INK);
            TextView hm = text(heroMetric, 36f, hmColor, true);
            hm.setFontFeatureSettings("tnum");
            hm.setLetterSpacing(-0.035f);
            LinearLayout.LayoutParams hmLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hmLp.topMargin = dp(10);
            body.addView(hm, hmLp);
            if (!empty(heroSub)) {
                TextView hs = text(heroSub, 13.5f, MUTED, false);
                LinearLayout.LayoutParams hsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                hsLp.topMargin = dp(2);
                body.addView(hs, hsLp);
            }
        }

        if (extraChart != null) {
            LinearLayout.LayoutParams ecLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ecLp.topMargin = dp(16);
            body.addView(extraChart, ecLp);
        }

        // Frameless Hairline Metrics Ledger (ZERO rounded-rectangle boxes!)
        if (metrics != null && metrics.length > 0) {
            View topRule = editorialHairline();
            LinearLayout.LayoutParams trLp = (LinearLayout.LayoutParams) topRule.getLayoutParams();
            trLp.topMargin = dp(18);
            topRule.setLayoutParams(trLp);
            body.addView(topRule);

            for (int mi = 0; mi < metrics.length; mi++) {
                String[] m = metrics[mi];
                LinearLayout mRow = new LinearLayout(this);
                mRow.setOrientation(LinearLayout.HORIZONTAL);
                mRow.setGravity(Gravity.CENTER_VERTICAL);
                mRow.setPadding(0, dp(12), 0, dp(12));
                mRow.addView(text(m[0], 13.5f, MUTED, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                int valCol = m[1] != null && (m[1].contains("~$") || m[1].contains("P90")) ? colGold()
                    : (m[1] != null && (m[1].startsWith("+$") || m[1].contains("fresh")) ? colEmerald() : INK);
                TextView mv = text(m[1], 14f, valCol, true);
                mv.setFontFeatureSettings("tnum");
                mRow.addView(mv);
                body.addView(mRow);
                body.addView(editorialHairline());
            }
        }

        // Deep-Dive Explanatory Paragraphs
        if (paragraphs != null && paragraphs.length > 0) {
            TextView anLbl = text("ANALYSIS & MARKET TAKEAWAYS", 11f, colSapphire(), true);
            anLbl.setLetterSpacing(0.12f);
            LinearLayout.LayoutParams alLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            alLp.topMargin = dp(20); alLp.bottomMargin = dp(10);
            body.addView(anLbl, alLp);
            for (String para : paragraphs) {
                if (empty(para)) continue;
                TextView pv = text(para, 15.5f, lightMode ? 0xFF27272A : 0xFFD4D4D8, false);
                pv.setLineSpacing(dp(5f), 1.0f);
                LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                pLp.bottomMargin = dp(14);
                body.addView(pv, pLp);
            }
        }

        if (onAction != null && !empty(actionLabel)) {
            View actTopRule = editorialHairline();
            LinearLayout.LayoutParams atLp = (LinearLayout.LayoutParams) actTopRule.getLayoutParams();
            atLp.topMargin = dp(8);
            actTopRule.setLayoutParams(atLp);
            body.addView(actTopRule);
            body.addView(editorialChevronRow(actionLabel, "Apply", colSapphire(), new Runnable() {
                public void run() {
                    dismiss.run();
                    onAction.run();
                }
            }));
            body.addView(editorialHairline());
        }

        FlipAnimator.morphInFromRect(page, srcRect, 310L);
    }

    private void renderInsightsTab() { renderInsightsTab(true); }

    private void renderInsightsTab(boolean animateStagger) {
        if (insightsBody == null) return;
        final List<Lead> pool = insightPool();
        if (insightsScopePill != null) {
            insightsScopePill.setText(pool.size() + (activeFilterCount() > 0 ? (" · Filter (" + activeFilterCount() + ") ⌄") : " roles · Filter ⌄"));
        }
        String filterSig = insightsLens + "|" + themeId + "|" + userStartYear + "|" + maxAgeDays + "|" + filter + "|" + remoteOnlyFilter + "|" + usOnlyFilter + "|" + levelFilter + "|" + minPayFilter + "|" + bonusEquityOnly + "|" + freshOnly + "|" + coreSweOnly + "|" + excludeBounties + "|" + hideSeen + "|" + hidden.size() + "|" + seen.size() + "|" + searchQuery + "|" + saved.size();
        String cacheKey = pool.size() + "_" + themeId + "_" + (loading ? 1 : 0) + "_" + filterSig;
        if (cacheKey.equals(insightsCacheKey) && insightsBody.getChildCount() > 0) return;
        insightsCacheKey = cacheKey;
        insightsBody.removeAllViews();
        final LinearLayout body = insightsBody;

        if (pool.isEmpty()) {
            TextView e = text(loading ? "Crunching live market data…" : "No matching roles in current filter · Tap Filter above to adjust.", 14.5f, MUTED, false);
            e.setGravity(Gravity.CENTER);
            e.setPadding(dp(12), dp(52), dp(12), dp(52));
            body.addView(e);
            return;
        }

        // Compute shared live statistics across pool
        List<Integer> sals = new ArrayList<>();
        List<Integer> tcs = new ArrayList<>();
        int equityCnt = 0;
        for (Lead l : pool) {
            if (l.baseMid >= 40000) sals.add(l.baseMid);
            else if (l.payAmount >= 40000) sals.add(l.payAmount);
            if (l.totalCompEst >= 40000) tcs.add(l.totalCompEst);
            if (l.equityEst > 0 || !empty(l.equityInfo)) equityCnt++;
        }
        Collections.sort(sals);
        Collections.sort(tcs);

        // Concise 1-line active scope summary
        long minPosted = Long.MAX_VALUE, maxPosted = 0L;
        int datedCnt = 0;
        for (Lead l : pool) {
            if (l.postedAt > 1577836800000L) {
                datedCnt++;
                if (l.postedAt < minPosted) minPosted = l.postedAt;
                if (l.postedAt > maxPosted) maxPosted = l.postedAt;
            }
        }
        if (datedCnt > 0) {
            java.text.SimpleDateFormat dfRange = new java.text.SimpleDateFormat("MMM d", Locale.US);
            long spanDays = Math.max(1L, Math.round((maxPosted - minPosted) / 86400000.0));
            TextView scopeLine = text(pool.size() + " roles · " + dfRange.format(new java.util.Date(minPosted))
                + " – " + dfRange.format(new java.util.Date(maxPosted)) + " (" + spanDays + "d)", 12f, FAINT, false);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.bottomMargin = dp(12);
            body.addView(scopeLine, slp);
        }

        if ("comp".equals(insightsLens)) {
            renderInsightsCompLens(body, pool, sals, tcs, equityCnt);
        } else if ("velocity".equals(insightsLens)) {
            renderInsightsVelocityLens(body, pool, sals);
        } else if ("market".equals(insightsLens)) {
            renderInsightsMarketLens(body, pool, sals);
        } else {
            renderInsightsOverviewLens(body, pool, sals, tcs, equityCnt);
        }
        if (animateStagger) FlipAnimator.staggerChildren(body, 14L, dp(8));
    }

    private void renderInsightsOverviewLens(final LinearLayout body, List<Lead> pool, List<Integer> sals, List<Integer> tcs, int equityCnt) {
        final int median = sals.isEmpty() ? 0 : sals.get(sals.size() / 2);
        final int medianTc = tcs.isEmpty() ? 0 : tcs.get(tcs.size() / 2);
        final int uYoe = userYoe();
        int uBucket = yoeBucketForYears(uYoe);
        final int uMedBase = liveBaseQuartilesForBucket(uBucket)[1];
        final int uMedTc = liveMedianTcForBucket(uBucket);
        final int eqPct = pool.isEmpty() ? 0 : (equityCnt * 100 / pool.size());

        final int p10v = sals.size() >= 10 ? sals.get(sals.size() / 10) : 0;
        final int p25v = sals.size() >= 10 ? sals.get(sals.size() / 4) : 0;
        final int p75v = sals.size() >= 10 ? sals.get((sals.size() * 3) / 4) : 0;
        final int p90v = sals.size() >= 10 ? sals.get((sals.size() * 9) / 10) : 0;
        final int fSalN = sals.size(), fPoolN = pool.size();

        final LinearLayout benchBlock = new LinearLayout(this);
        benchBlock.setOrientation(LinearLayout.VERTICAL);

        TextView ey = text("YOUR " + uYoe + "Y SWE BENCHMARK · SINCE " + userStartYear, 11f, colSapphire(), true);
        ey.setLetterSpacing(0.11f);
        benchBlock.addView(ey);

        LinearLayout heroRow = new LinearLayout(this);
        heroRow.setOrientation(LinearLayout.HORIZONTAL);
        heroRow.setPadding(0, dp(8), 0, dp(6));

        LinearLayout hb1 = new LinearLayout(this);
        hb1.setOrientation(LinearLayout.VERTICAL);
        TextView hb1v = text("$" + fmtK(uMedBase), 32f, INK, true);
        hb1v.setFontFeatureSettings("tnum"); hb1v.setLetterSpacing(-0.03f);
        hb1.addView(hb1v);
        hb1.addView(text("Peer median base", 12f, MUTED, false));
        heroRow.addView(hb1, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout hb2 = new LinearLayout(this);
        hb2.setOrientation(LinearLayout.VERTICAL);
        TextView hb2v = text("~$" + fmtK(uMedTc), 32f, colGold(), true);
        hb2v.setFontFeatureSettings("tnum"); hb2v.setLetterSpacing(-0.03f);
        hb2.addView(hb2v);
        hb2.addView(text("Est. Total Comp", 12f, MUTED, false));
        heroRow.addView(hb2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        benchBlock.addView(heroRow);

        int deltaVsMkt = uMedBase - median;
        if (median > 0) {
            TextView deltaV = text((deltaVsMkt >= 0 ? "+$" : "-$") + fmtK(Math.abs(deltaVsMkt))
                + " vs all-market median · Tap for percentiles  ›", 12.5f, deltaVsMkt >= 0 ? colEmerald() : MUTED, true);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            dlp.topMargin = dp(2); dlp.bottomMargin = dp(14);
            benchBlock.addView(deltaV, dlp);
        }

        // 4-Stat Hairline Ledger (Zero Boxes)
        benchBlock.addView(editorialHairline());
        LinearLayout statRow = new LinearLayout(this);
        statRow.setOrientation(LinearLayout.HORIZONTAL);
        statRow.setPadding(0, dp(12), 0, dp(12));
        String[][] stats = {
            {"Live roles", String.valueOf(fPoolN), "ink"},
            {"Median base", "$" + fmtK(median), "ink"},
            {"Median TC", medianTc > 0 ? ("~$" + fmtK(medianTc)) : "—", "gold"},
            {"With equity", eqPct + "%", "sapphire"}
        };
        for (int si = 0; si < stats.length; si++) {
            LinearLayout sc = new LinearLayout(this);
            sc.setOrientation(LinearLayout.VERTICAL);
            int valCol = "gold".equals(stats[si][2]) ? colGold() : ("sapphire".equals(stats[si][2]) ? colSapphire() : INK);
            TextView sv = text(stats[si][1], 16f, valCol, true);
            sv.setFontFeatureSettings("tnum");
            sc.addView(sv);
            sc.addView(text(stats[si][0], 11f, MUTED, false));
            statRow.addView(sc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        benchBlock.addView(statRow);
        benchBlock.addView(editorialHairline());

        if (sals.size() >= 10) {
            benchBlock.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    String[][] mRows = {
                        {"Your Peer Median (" + uYoe + "y)", "$" + fmtK(uMedBase) + " base"},
                        {"All-Market Median Base", "$" + fmtK(median)},
                        {"All-Market Median Est. TC", medianTc > 0 ? ("~$" + fmtK(medianTc)) : "—"},
                        {"10th – 90th Percentile Span", "$" + fmtK(p10v) + " – $" + fmtK(p90v)},
                        {"Interquartile Range (P25–P75)", "$" + fmtK(p25v) + " – $" + fmtK(p75v)},
                        {"Roles Listing Equity / RSUs", eqPct + "% of " + fPoolN + " roles"}
                    };
                    String[] paras = {
                        "Calibrated to Software Engineers with " + uYoe + " years of experience (started " + userStartYear + "), your peer median sits at $" + fmtK(uMedBase) + " base against an overall market median of $" + fmtK(median) + " across " + fSalN + " salary-transparent roles.",
                        "The middle 50% of active offers cluster between $" + fmtK(p25v) + " (P25) and $" + fmtK(p75v) + " (P75), while top-decile P90 offers clear $" + fmtK(p90v) + " base before equity and bonus multipliers.",
                        "About " + eqPct + "% of these roles explicitly specify equity or performance bonus grants. Switch Radar sort to Highest Est. TC to prioritize total package leaders."
                    };
                    openInsightDetail(benchBlock, "COMPENSATION CALIBRATION", uYoe + "y SWE Compensation & Market Percentiles",
                        "$" + fmtK(uMedBase), "Your " + uYoe + "y peer base median · $" + fmtK(p25v) + "–$" + fmtK(p75v) + " market IQR",
                        mRows, paras, null, null, null);
                }
            });
        }
        body.addView(benchBlock);

        // 2. Frameless Base Salary Distribution Curve
        if (sals.size() >= 10) {
            body.addView(editorialDivider());
            int[] curveBins = new int[7];
            String[] curveLbls = {"$100k", "$140k", "$180k", "$220k", "$260k", "$300k", "$340k+"};
            String[] curveRanges = {"$80k–$120k", "$120k–$160k", "$160k–$200k", "$200k–$240k", "$240k–$280k", "$280k–$320k", "$320k+"};
            for (int v : sals) {
                int idx = Math.max(0, Math.min(6, (v - 80000) / 40000));
                curveBins[idx]++;
            }
            float f25 = (p25v - 100000f) / 240000f;
            float fMed = (median - 100000f) / 240000f;
            float f75 = (p75v - 100000f) / 240000f;
            float f90 = (p90v - 100000f) / 240000f;

            final LinearLayout curveSection = new LinearLayout(this);
            curveSection.setOrientation(LinearLayout.VERTICAL);
            curveSection.addView(editorialSectionHeader("Base Salary Distribution", "Drag curve to inspect · P25–P75 highlighted", new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    String[][] mRows = {
                        {"10th Percentile (P10)", "$" + fmtK(p10v)},
                        {"25th Percentile (P25)", "$" + fmtK(p25v)},
                        {"Market Median (P50)", "$" + fmtK(median)},
                        {"75th Percentile (P75)", "$" + fmtK(p75v)},
                        {"90th Percentile (P90)", "$" + fmtK(p90v)},
                        {"Roles Listing Equity / RSUs", eqPct + "% of " + fPoolN + " roles"}
                    };
                    String[] paras = {
                        "Across " + fSalN + " salary-transparent Software Engineering roles in your active filter set, base compensation spans from $" + fmtK(p25v) + " at P25 to $" + fmtK(p75v) + " at P75, with a live market median of $" + fmtK(median) + ".",
                        "The highlighted Sapphire band marks the middle 50% of offers, while the glowing Emerald marker locks your live market median.",
                        "Drag your finger anywhere across the curve to inspect exact role counts per $40k salary bucket and see what top-% percentile each compensation target represents."
                    };
                    openInsightDetail(curveSection, "DISTRIBUTION ANALYSIS", "Base Salary Distribution Curve",
                        "$" + fmtK(median), "Live median across " + fSalN + " transparent openings",
                        mRows, paras, null, null, null);
                }
            }));
            InsightsChartViews.CompCurveView curveView = new InsightsChartViews.CompCurveView(
                this, curveBins, curveLbls, curveRanges, sals.size(),
                f25, fMed, f75, f90, "$" + fmtK(p25v), "$" + fmtK(median), "$" + fmtK(p75v), lightMode);
            curveSection.addView(curveView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(176)));
            body.addView(curveSection);
        }

        // 3. Frameless Pipeline & Leverage + Editorial Chevron Rows
        body.addView(editorialDivider());
        List<Integer> savSals = new ArrayList<>();
        int cBook = 0, cApp = 0, cInt = 0;
        for (Lead l : allLeads) {
            if (!saved.contains(l.id)) continue;
            int bv = l.baseMid >= 40000 ? l.baseMid : (l.payAmount >= 40000 ? l.payAmount : 0);
            if (bv > 0) savSals.add(bv);
            String st = stageOf(l.id);
            if ("interview".equals(st)) cInt++; else if ("applied".equals(st)) cApp++; else cBook++;
        }
        Collections.sort(savSals);
        int savMed = savSals.isEmpty() ? 0 : savSals.get(savSals.size() / 2);
        int activeSaved = cBook + cApp + cInt;

        body.addView(editorialSectionHeader("Your Pipeline & Leverage", null, null));
        if (savMed > 0) {
            TextView pHero = text("$" + fmtK(savMed) + " saved median", 26f, INK, true);
            pHero.setFontFeatureSettings("tnum"); pHero.setLetterSpacing(-0.03f);
            body.addView(pHero);
            int diff = savMed - median;
            TextView pSub = text((median > 0 ? ((diff >= 0 ? "+$" : "-$") + fmtK(Math.abs(diff)) + " vs market · ") : "")
                + activeSaved + " active in pipeline", 12.5f, diff >= 0 ? colEmerald() : MUTED, true);
            LinearLayout.LayoutParams psp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            psp.topMargin = dp(2);
            body.addView(pSub, psp);
        } else {
            body.addView(text("Save roles from Radar or Daily 15 to benchmark your portfolio.", 13f, MUTED, false));
        }

        LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        barLp.topMargin = dp(12); barLp.bottomMargin = dp(8);
        body.addView(new InsightsChartViews.ProportionSplitBarView(
            this,
            new float[]{Math.max(1, cBook), cApp, cInt, Math.max(0, seen.size() - saved.size())},
            new String[]{"Saved (" + cBook + ")", "Applied (" + cApp + ")", "Interview (" + cInt + ")", "Viewed (" + seen.size() + ")"},
            new int[]{colGold(), colSapphire(), colEmerald(), colSlate()}, lightMode), barLp);

        body.addView(editorialHairline());
        body.addView(editorialChevronRow("Saved Pipeline", activeSaved + " active", colGold(), new Runnable() {
            public void run() { switchTab("saved", true); }
        }));
        body.addView(editorialHairline());
        body.addView(editorialChevronRow("Daily 15 Triage", "15 curated", colEmerald(), new Runnable() {
            public void run() { openDailyTriage(0, new HashSet<String>()); }
        }));
        body.addView(editorialHairline());
        body.addView(editorialChevronRow("Skills & Profile", skillsList.size() + " skills · " + uYoe + "y", colSapphire(), new Runnable() {
            public void run() { showSkillsStudio(true); }
        }));
        body.addView(editorialHairline());
    }

    private void renderInsightsCompLens(LinearLayout body, List<Lead> pool, List<Integer> sals, List<Integer> tcs, int equityCnt) {
        final int median = sals.isEmpty() ? 0 : sals.get(sals.size() / 2);
        final int medianTc = tcs.isEmpty() ? 0 : tcs.get(tcs.size() / 2);
        final int uYoe = userYoe();
        int uBucket = yoeBucketForYears(uYoe);
        final int uMedBase = liveBaseQuartilesForBucket(uBucket)[1];
        final int eqPct = pool.isEmpty() ? 0 : (equityCnt * 100 / pool.size());

        // 1. Market Percentiles (P10–P90)
        if (sals.size() >= 10) {
            final int p10v = sals.get(sals.size() / 10);
            final int p25v = sals.get(sals.size() / 4);
            final int medv = median;
            final int p75v = sals.get((sals.size() * 3) / 4);
            final int p90v = sals.get((sals.size() * 9) / 10);
            final int fSalN = sals.size(), fPoolN = pool.size();

            final LinearLayout pctSection = new LinearLayout(this);
            pctSection.setOrientation(LinearLayout.VERTICAL);
            pctSection.addView(editorialSectionHeader("Market Percentiles (P10–P90)",
                "Sapphire marks P25–P75 · Gold marks P90 · Emerald marks your " + uYoe + "y tier",
                new View.OnClickListener() {
                    public void onClick(View v) {
                        haptics.tick(v);
                        String[][] mRows = {
                            {"Your Peer Median (" + uYoe + "y)", "$" + fmtK(uMedBase) + " base"},
                            {"10th Percentile (P10)", "$" + fmtK(p10v)},
                            {"25th Percentile (P25)", "$" + fmtK(p25v)},
                            {"Market Median (P50)", "$" + fmtK(medv)},
                            {"75th Percentile (P75)", "$" + fmtK(p75v)},
                            {"90th Percentile (P90)", "$" + fmtK(p90v)},
                            {"Est. Total Comp Median", medianTc > 0 ? ("~$" + fmtK(medianTc)) : "—"}
                        };
                        String[] paras = {
                            "Across " + fSalN + " salary-transparent Software Engineering roles (from " + fPoolN + " live postings), the middle 50% of base offers sit between $" + fmtK(p25v) + " and $" + fmtK(p75v) + ".",
                            "Roles above $" + fmtK(p90v) + " clear the 90th percentile on base pay alone before RSU refreshers or cash bonuses."
                        };
                        openInsightDetail(pctSection, "PERCENTILE LEDGER", "Base Pay Quantiles (P10–P90)",
                            "$" + fmtK(medv), "Your " + uYoe + "y peer median sits at $" + fmtK(uMedBase),
                            mRows, paras, null, null, null);
                    }
                }));

            InsightsChartViews.CompQuantileStripView strip = new InsightsChartViews.CompQuantileStripView(
                this, p10v, p25v, medv, p75v, p90v, uMedBase, uYoe, lightMode);
            pctSection.addView(strip, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));

            pctSection.addView(editorialHairline());
            TextView yoeCurveLbl = sectionLabel("YOE PAY PROGRESSION CURVE (P25–P75 BAND · DRAG TO INSPECT)");
            LinearLayout.LayoutParams yclp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            yclp.topMargin = dp(12); yclp.bottomMargin = dp(6);
            pctSection.addView(yoeCurveLbl, yclp);

            String[] tierLbls = {"0–2y", "3–5y", "6–8y", "9y+"};
            int[] tierP25 = new int[4], tierMed = new int[4], tierP75 = new int[4];
            for (int ti = 0; ti < 4; ti++) {
                int[] q = liveBaseQuartilesForBucket(ti);
                tierP25[ti] = q[0];
                tierMed[ti] = q[1];
                tierP75[ti] = q[2];
            }
            InsightsChartViews.YoeCompCurveView curve = new InsightsChartViews.YoeCompCurveView(
                this, tierLbls, tierP25, tierMed, tierP75, yoeBucketForYears(uYoe), lightMode);
            pctSection.addView(curve, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(178)));
            body.addView(pctSection);
            body.addView(editorialDivider());
        }

        // 2. Top-Paying Companies Range Dumbbells
        Map<String, List<Integer>> coCompMap = new LinkedHashMap<>();
        Map<String, String> coProperName = new LinkedHashMap<>();
        for (Lead l : pool) {
            int baseV = l.baseMid >= 40000 ? l.baseMid : (l.payAmount >= 40000 ? l.payAmount : 0);
            if (baseV >= 60000 && !empty(l.company)) {
                String ck = l.company.trim().toLowerCase(Locale.US);
                coProperName.put(ck, l.company.trim());
                List<Integer> cl = coCompMap.get(ck);
                if (cl == null) { cl = new ArrayList<>(); coCompMap.put(ck, cl); }
                cl.add(baseV);
            }
        }
        final List<Object[]> topCos = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> e : coCompMap.entrySet()) {
            List<Integer> v = e.getValue();
            if (v.size() < 3) continue;
            Collections.sort(v);
            topCos.add(new Object[]{coProperName.get(e.getKey()), v.get(v.size() / 4), v.get(v.size() / 2), v.get((v.size() * 3) / 4), v.size()});
        }
        Collections.sort(topCos, new Comparator<Object[]>() {
            public int compare(Object[] a, Object[] b) { return Integer.compare((Integer) b[2], (Integer) a[2]); }
        });
        if (!topCos.isEmpty()) {
            final LinearLayout coSection = new LinearLayout(this);
            coSection.setOrientation(LinearLayout.VERTICAL);
            coSection.addView(editorialSectionHeader("Top-Paying Companies", "P25–Med–P75 span · Tap any employer to filter Radar", new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    int nShow = Math.min(6, topCos.size());
                    String[][] mRows = new String[nShow][2];
                    for (int k = 0; k < nShow; k++) {
                        Object[] tr = topCos.get(k);
                        mRows[k] = new String[]{tr[0] + " (" + tr[4] + " roles)", "$" + fmtK((Integer) tr[1]) + " – $" + fmtK((Integer) tr[3]) + " (med $" + fmtK((Integer) tr[2]) + ")"};
                    }
                    Object[] top1 = topCos.get(0);
                    String[] paras = {
                        top1[0] + " leads your filtered employers with a $" + fmtK((Integer) top1[2]) + " median base salary across " + top1[4] + " active roles (P25–P75: $" + fmtK((Integer) top1[1]) + "–$" + fmtK((Integer) top1[3]) + ").",
                        "Each dumbbell bar maps P25 to P75 base pay with the glowing dot pinned at the company median. Tap any employer row on Insights to filter Radar straight to their open engineering reqs."
                    };
                    openInsightDetail(coSection, "EMPLOYER BENCHMARKS", "Highest-Paying Employers",
                        "$" + fmtK((Integer) top1[2]), top1[0] + " leads " + topCos.size() + " employers with 3+ priced openings",
                        mRows, paras, null, null, null);
                }
            }));

            int maxScale = Math.max(340000, (Integer) topCos.get(0)[3]);
            int minScale = 100000;
            for (int i = 0; i < Math.min(7, topCos.size()); i++) {
                final Object[] row = topCos.get(i);
                final String cName = (String) row[0];
                int p25 = (Integer) row[1], med = (Integer) row[2], p75 = (Integer) row[3], cnt = (Integer) row[4];
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, dp(9), 0, dp(9));
                TextView nm = text(cName + " (" + cnt + ")", 13f, INK, true);
                nm.setSingleLine(true);
                nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
                r.addView(nm, new LinearLayout.LayoutParams(dp(116), ViewGroup.LayoutParams.WRAP_CONTENT));
                InsightsChartViews.RangeDumbbellView db = new InsightsChartViews.RangeDumbbellView(
                    this, (p25 - minScale) / (float) (maxScale - minScale),
                    (med - minScale) / (float) (maxScale - minScale),
                    (p75 - minScale) / (float) (maxScale - minScale), lightMode);
                r.addView(db, new LinearLayout.LayoutParams(0, dp(18), 1f));
                TextView val = text("$" + fmtK(med), 13f, colEmerald(), true);
                val.setFontFeatureSettings("tnum");
                val.setGravity(Gravity.RIGHT);
                r.addView(val, new LinearLayout.LayoutParams(dp(56), ViewGroup.LayoutParams.WRAP_CONTENT));
                r.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { haptics.tick(v); jumpToRadarSearch(cName); }
                });
                coSection.addView(r);
            }
            body.addView(coSection);
            body.addView(editorialDivider());
        }

        // 3. Pay by Experience Tier
        final LinearLayout yoeSection = new LinearLayout(this);
        yoeSection.setOrientation(LinearLayout.VERTICAL);
        yoeSection.addView(editorialSectionHeader("Pay by Experience Tier", "Base / Est. TC median across seniority bands", new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                String[][] mRows = new String[4][2];
                for (int b = 0; b < 4; b++) {
                    int[] q = liveBaseQuartilesForBucket(b);
                    mRows[b] = new String[]{yoeBucketLabel(b) + " (n=" + q[3] + ")", "$" + fmtK(q[1]) + " base · ~$" + fmtK(liveMedianTcForBucket(b)) + " TC"};
                }
                String[] paras = {
                    "Compensation scales nonlinearly across engineering seniority bands as equity refreshers and staff/principal cash targets stack above senior IC base pay.",
                    "Calibrated directly from active US USD postings with explicit YoE requirements or role-level signals."
                };
                openInsightDetail(yoeSection, "CAREER LADDER", "Base & Est. TC by Seniority Tier",
                    "$" + fmtK(uMedBase), "Your current tier median (" + yoeBucketLabel(uBucket) + ")",
                    mRows, paras, null, null, null);
            }
        }));
        int maxYoeMed = 290000;
        for (int b = 0; b < 4; b++) {
            int[] q = liveBaseQuartilesForBucket(b);
            int mb = q[1], bn = q[3], mtc = liveMedianTcForBucket(b);
            boolean isMe = (b == uBucket);
            int tierCol = isMe ? colEmerald() : (b == 3 ? colGold() : (b == 2 ? colSapphire() : colSlate()));
            yoeSection.addView(barRow(yoeBucketLabel(b) + (isMe ? " · You" : "") + " (" + bn + ")", mb / (float) maxYoeMed,
                "$" + fmtK(mb) + " / $" + fmtK(mtc), tierCol, null));
        }
        body.addView(yoeSection);
    }

    private void renderInsightsVelocityLens(LinearLayout body, List<Lead> pool, List<Integer> sals) {
        long nowT = System.currentTimeMillis();
        long minTs = Long.MAX_VALUE, maxTs = 0L;
        List<Long> validTs = new ArrayList<>();
        int f24 = 0, f72 = 0, f7d = 0, f30d = 0, fOld = 0;
        int[] weekdayHits = new int[7];
        java.util.Calendar cal = java.util.Calendar.getInstance();
        List<Lead> freshOutliers = new ArrayList<>();

        for (Lead l : pool) {
            int baseV = l.baseMid >= 40000 ? l.baseMid : (l.payAmount >= 40000 ? l.payAmount : 0);
            if (l.postedAt > 1577836800000L && l.postedAt <= nowT + 86400000L) {
                validTs.add(l.postedAt);
                if (l.postedAt < minTs) minTs = l.postedAt;
                if (l.postedAt > maxTs) maxTs = l.postedAt;
                long ageMs = Math.max(0L, nowT - l.postedAt);
                if (ageMs <= 86400000L) f24++;
                if (ageMs <= 3L * 86400000L) f72++;
                if (ageMs <= 7L * 86400000L) f7d++;
                if (ageMs <= 30L * 86400000L) f30d++; else fOld++;
                cal.setTimeInMillis(l.postedAt);
                weekdayHits[(cal.get(java.util.Calendar.DAY_OF_WEEK) + 5) % 7]++;
                if (ageMs <= 72L * 3600000L && baseV >= 230000) freshOutliers.add(l);
            } else {
                fOld++;
            }
        }

        // 1. 72-Hour Golden Window
        final LinearLayout momSection = new LinearLayout(this);
        momSection.setOrientation(LinearLayout.VERTICAL);
        final int ffTotal = pool.size(), ff24 = f24, ff72 = f72, ff7d = f7d, ff30d = f30d, ffOld = fOld;
        final int datedN = validTs.size();
        momSection.addView(editorialSectionHeader("72-Hour Golden Window", null, new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                int freshPct = ffTotal > 0 ? Math.round((ff72 * 100f) / ffTotal) : 0;
                int ghostPct = ffTotal > 0 ? Math.round((ffOld * 100f) / ffTotal) : 0;
                String[][] mRows = {
                    {"Last 24 Hours", ff24 + " roles"},
                    {"Last 72 Hours (Golden Window)", ff72 + " roles (" + freshPct + "%)"},
                    {"Last 7 Days", ff7d + " roles"},
                    {"Last 30 Days", ff30d + " roles"},
                    {"30d+ / Undated Evergreen", ffOld + " roles (" + ghostPct + "%)"}
                };
                String[] paras = {
                    "Recruiting conversion drops sharply once a req ages past its initial review wave. Right now, " + ff72 + " openings (" + freshPct + "% of " + ffTotal + " roles) sit inside the high-signal 72-hour window.",
                    "Meanwhile, " + ffOld + " roles (" + ghostPct + "%) are undated evergreen pipelines or open 30+ days. Filter Radar to 3d inside Filters & Sort whenever you want to focus strictly on newly approved headcount."
                };
                openInsightDetail(momSection, "HIRING VELOCITY", "Freshness & Ghost-Req Exposure",
                    ff72 + " fresh", ff24 + " posted in last 24h · " + datedN + " dated roles",
                    mRows, paras, null, new Runnable() {
                        public void run() {
                            maxAgeDays = 3; insightsCacheKey = "";
                            saveFilters(); rebuildCategoryChips(); render(); switchTab("radar", true);
                        }
                    }, "Filter Radar to Last 72 Hours");
            }
        }));
        TextView heroNum = text(f72 + " fresh roles", 28f, INK, true);
        heroNum.setFontFeatureSettings("tnum"); heroNum.setLetterSpacing(-0.03f);
        momSection.addView(heroNum);
        TextView heroSub = text(f24 + " posted in the last 24h · " + f7d + " in the last 7d", 12.5f, colEmerald(), true);
        LinearLayout.LayoutParams hsp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hsp.topMargin = dp(2); hsp.bottomMargin = dp(12);
        momSection.addView(heroSub, hsp);

        int aged7to30 = Math.max(0, f30d - f7d);
        InsightsChartViews.ProportionSplitBarView ageBar = new InsightsChartViews.ProportionSplitBarView(
            this,
            new float[]{f7d, aged7to30, fOld},
            new String[]{"<7d Fresh (" + f7d + ")", "7–30d (" + aged7to30 + ")", "30d+ / Undated (" + fOld + ")"},
            new int[]{colEmerald(), colIce(), colSlate()}, lightMode);
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        abLp.bottomMargin = dp(8);
        momSection.addView(ageBar, abLp);

        momSection.addView(editorialHairline());
        momSection.addView(editorialChevronRow("Filter Radar to Last 72 Hours", f72 + " roles", colEmerald(), new Runnable() {
            public void run() {
                maxAgeDays = 3;
                insightsCacheKey = "";
                saveFilters(); rebuildCategoryChips(); render();
                switchTab("radar", true);
            }
        }));
        momSection.addView(editorialHairline());
        body.addView(momSection);

        // 2. Posting Volume Timeline
        if (validTs.size() >= 3 && maxTs > minTs) {
            body.addView(editorialDivider());
            long atDayMs = 86400000L;
            int totalDays = Math.max(2, (int) Math.ceil((maxTs - minTs) / (double) atDayMs) + 1);
            int buckets = Math.min(totalDays, 36);
            int[] counts = new int[buckets];
            String[] labels = new String[buckets];
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM d", Locale.US);
            long spanMs = Math.max(atDayMs, maxTs - minTs);
            for (long ts : validTs) {
                int idx = Math.max(0, Math.min(buckets - 1, (int) Math.floor(((ts - minTs) / (double) spanMs) * (buckets - 1))));
                counts[idx]++;
            }
            for (int i = 0; i < buckets; i++) labels[i] = sdf.format(new java.util.Date(minTs + Math.round((spanMs / (double) Math.max(1, buckets - 1)) * i)));
            int peakCnt = 0; String peakDay = "";
            for (int bi = 0; bi < counts.length; bi++) if (counts[bi] >= peakCnt) { peakCnt = counts[bi]; peakDay = labels[bi]; }
            final int ffPeak = peakCnt; final String ffPeakDay = peakDay;

            final LinearLayout atSection = new LinearLayout(this);
            atSection.setOrientation(LinearLayout.VERTICAL);
            atSection.addView(editorialSectionHeader("Posting Volume Timeline", "Scrub across dates · Shaded right edge marks recent 72h", new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v);
                    String[][] mRows = {
                        {"Peak Single-Day Drop", ffPeakDay + " (" + ffPeak + " roles)"},
                        {"Dated Openings Analyzed", datedN + " of " + ffTotal},
                        {"Last 72 Hours", ff72 + " openings"}
                    };
                    String[] paras = {
                        "Across " + datedN + " roles with verified ATS publish timestamps, hiring volume spiked highest on " + ffPeakDay + " with " + ffPeak + " roles opened.",
                        "Scrub across the timeline chart to inspect daily hiring waves and identify fresh headcount surges."
                    };
                    openInsightDetail(atSection, "TIMELINE INTELLIGENCE", "All-Time Job Posting Timeline",
                        ffPeakDay, "Peak daily volume · " + ffPeak + " openings launched",
                        mRows, paras, null, null, null);
                }
            }));
            atSection.addView(new InsightsChartViews.AllTimeTimelineView(this, labels, counts, lightMode),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(156)));
            body.addView(atSection);
        }

        // 3. Weekday Hiring Cadence
        body.addView(editorialDivider());
        String[] fullDays = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
        int bestDow = 0;
        for (int i = 1; i < 7; i++) if (weekdayHits[i] > weekdayHits[bestDow]) bestDow = i;
        body.addView(editorialSectionHeader("Weekday Hiring Cadence",
            fullDays[bestDow] + " sees the most new drops (" + weekdayHits[bestDow] + " openings)", null));
        body.addView(new InsightsChartViews.WeekdayHeatView(this, weekdayHits, lightMode),
            new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(88)));

        // 4. Fresh $230k+ Drops (72h)
        if (!freshOutliers.isEmpty()) {
            body.addView(editorialDivider());
            Collections.sort(freshOutliers, new Comparator<Lead>() {
                public int compare(Lead a, Lead b) { return Integer.compare(Math.max(b.baseMid, b.payAmount), Math.max(a.baseMid, a.payAmount)); }
            });
            body.addView(editorialSectionHeader("Fresh $230k+ Drops (72h)", "Tap any role to inspect full breakdown", null));
            body.addView(editorialHairline());
            int nOut = Math.min(5, freshOutliers.size());
            for (int i = 0; i < nOut; i++) {
                final Lead ol = freshOutliers.get(i);
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, dp(12), 0, dp(12));
                LinearLayout colT = new LinearLayout(this);
                colT.setOrientation(LinearLayout.VERTICAL);
                TextView ot = text(cleanDisplayTitle(ol), 14.5f, INK, true);
                ot.setMaxLines(1); ot.setEllipsize(android.text.TextUtils.TruncateAt.END);
                colT.addView(ot);
                colT.addView(text((empty(ol.company) ? ol.source : ol.company) + " · " + postedLabel(ol.postedAt), 12f, MUTED, false));
                r.addView(colT, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView pv = text(displayPay(ol), 13.5f, colGold(), true);
                pv.setFontFeatureSettings("tnum");
                r.addView(pv);
                r.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { haptics.tick(v); hasSourceRect = v.getGlobalVisibleRect(lastSourceRect); openDetail(ol); }
                });
                body.addView(r);
                body.addView(editorialHairline());
            }
        }
    }

    private void renderInsightsMarketLens(LinearLayout body, List<Lead> pool, List<Integer> sals) {
        String[] trackNames = {"AI / ML", "Infra / Systems", "Backend", "Full-Stack", "Frontend", "Mobile", "Data"};
        String[] trackSearch = {"ai", "infrastructure", "backend", "full stack", "frontend", "mobile", "data"};
        List<List<Integer>> trackSals = new ArrayList<>();
        int[] trackCnts = new int[trackNames.length];
        for (int i = 0; i < trackNames.length; i++) trackSals.add(new ArrayList<Integer>());

        String[] hubNames = {"SF Bay Area", "New York", "Seattle", "Remote", "Other US"};
        List<List<Integer>> hubSals = new ArrayList<>();
        int[] hubCnts = new int[hubNames.length];
        for (int i = 0; i < hubNames.length; i++) hubSals.add(new ArrayList<Integer>());

        int overallMed = sals.isEmpty() ? 175000 : sals.get(sals.size() / 2);
        Map<String, List<Integer>> skSalMap = new java.util.HashMap<>();
        Map<String, Integer> surgeMap = new java.util.HashMap<>();
        long twoWeeksAgo = System.currentTimeMillis() - 14L * 86400000L;

        for (Lead l : pool) {
            int baseV = l.baseMid >= 40000 ? l.baseMid : (l.payAmount >= 40000 ? l.payAmount : 0);
            String tl = (l.title == null ? "" : l.title).toLowerCase(Locale.US);
            int ti = -1;
            if (tl.contains("ai") || tl.contains("ml") || tl.contains("machine learning") || tl.contains("llm") || tl.contains("research")) ti = 0;
            else if (tl.contains("infra") || tl.contains("platform") || tl.contains("systems") || tl.contains("distributed") || tl.contains("cloud")) ti = 1;
            else if (tl.contains("backend") || tl.contains("back-end") || tl.contains("api")) ti = 2;
            else if (tl.contains("full stack") || tl.contains("full-stack") || tl.contains("fullstack") || tl.contains("product")) ti = 3;
            else if (tl.contains("frontend") || tl.contains("front-end") || tl.contains("ui ") || tl.contains("web")) ti = 4;
            else if (tl.contains("ios") || tl.contains("android") || tl.contains("mobile")) ti = 5;
            else if (tl.contains("data") || tl.contains("analytics")) ti = 6;
            if (ti >= 0) { trackCnts[ti]++; if (baseV > 0) trackSals.get(ti).add(baseV); }

            String ml = (l.meta == null ? "" : l.meta).toLowerCase(Locale.US);
            int hi = 4;
            if (ml.contains("san francisco") || ml.contains("palo alto") || ml.contains("menlo park") || ml.contains("mountain view") || ml.contains("bay area") || ml.contains("sunnyvale")) hi = 0;
            else if (ml.contains("new york") || ml.contains("nyc") || ml.contains("brooklyn")) hi = 1;
            else if (ml.contains("seattle") || ml.contains("bellevue") || ml.contains("redmond")) hi = 2;
            else if (l.isRemote) hi = 3;
            hubCnts[hi]++;
            if (baseV > 0) hubSals.get(hi).add(baseV);

            if (l.baseMid >= 45000 && !empty(l.techStack)) {
                for (String tk : l.techStack.split(" · ")) {
                    String s = tk.trim();
                    if (s.isEmpty()) continue;
                    List<Integer> arr = skSalMap.get(s);
                    if (arr == null) { arr = new ArrayList<>(); skSalMap.put(s, arr); }
                    arr.add(l.baseMid);
                }
            }
            if (l.postedAt >= twoWeeksAgo && !empty(l.company)) {
                surgeMap.put(l.company, (surgeMap.containsKey(l.company) ? surgeMap.get(l.company) : 0) + 1);
            }
        }

        // 1. Engineering Specialties
        final LinearLayout specSection = new LinearLayout(this);
        specSection.setOrientation(LinearLayout.VERTICAL);
        final int[] specMeds = new int[trackNames.length];
        int maxSpecMed = 1;
        for (int i = 0; i < trackNames.length; i++) {
            List<Integer> ts = trackSals.get(i);
            if (!ts.isEmpty()) { Collections.sort(ts); specMeds[i] = ts.get(ts.size() / 2); if (specMeds[i] > maxSpecMed) maxSpecMed = specMeds[i]; }
        }
        specSection.addView(editorialSectionHeader("Engineering Specialties", "Tap any track bar to filter Radar directly", new View.OnClickListener() {
            public void onClick(View v) {
                haptics.tick(v);
                List<String[]> rows = new ArrayList<>();
                for (int i = 0; i < trackNames.length; i++) {
                    if (trackCnts[i] > 0) rows.add(new String[]{trackNames[i] + " (" + trackCnts[i] + " roles)", specMeds[i] > 0 ? ("$" + fmtK(specMeds[i]) + " median base") : "Unlisted"});
                }
                openInsightDetail(specSection, "SPECIALTY LADDER", "Compensation Across Engineering Tracks",
                    specMeds[0] > 0 ? ("$" + fmtK(specMeds[0])) : ("$" + fmtK(overallMed)),
                    "Tap any track bar on Insights to filter Radar directly",
                    rows.toArray(new String[0][]), new String[]{
                        "Specialized AI/ML and Distributed Infrastructure roles consistently anchor the top of the software engineering pay curve, while Full-Stack and Product roles supply the largest steady volume of openings.",
                        "Use Radar's instant search or tap any specialty bar to pivot the feed straight into your target track."
                    }, null, null, null);
            }
        }));
        for (int i = 0; i < trackNames.length; i++) {
            if (trackCnts[i] == 0) continue;
            final String sq = trackSearch[i];
            String valStr = specMeds[i] > 0 ? ("$" + fmtK(specMeds[i]) + " · " + trackCnts[i]) : (trackCnts[i] + " roles");
            int trackCol = i == 0 ? colSapphire() : (i == 1 ? colIce() : colSlate());
            specSection.addView(barRow(trackNames[i], specMeds[i] > 0 ? (specMeds[i] / (float) maxSpecMed) : 0.2f,
                valStr, trackCol, new Runnable() { public void run() { jumpToRadarSearch(sq); } }));
        }
        body.addView(specSection);
        body.addView(editorialDivider());

        // 2. Geography & Tech Hubs
        body.addView(editorialSectionHeader("Geography & Tech Hubs", null, null));
        LinearLayout.LayoutParams hbp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        hbp.bottomMargin = dp(8);
        body.addView(new InsightsChartViews.ProportionSplitBarView(
            this,
            new float[]{hubCnts[3], hubCnts[0], hubCnts[1], hubCnts[2] + hubCnts[4]},
            new String[]{"Remote (" + hubCnts[3] + ")", "SF Bay (" + hubCnts[0] + ")", "NYC (" + hubCnts[1] + ")", "Seattle/Other (" + (hubCnts[2] + hubCnts[4]) + ")"},
            new int[]{colEmerald(), colSapphire(), colGold(), colSlate()}, lightMode), hbp);
        int maxHubMed = 1;
        int[] hubMeds = new int[hubNames.length];
        for (int i = 0; i < hubNames.length; i++) {
            List<Integer> hs = hubSals.get(i);
            if (!hs.isEmpty()) { Collections.sort(hs); hubMeds[i] = hs.get(hs.size() / 2); if (hubMeds[i] > maxHubMed) maxHubMed = hubMeds[i]; }
        }
        for (int i = 0; i < hubNames.length; i++) {
            if (hubCnts[i] == 0) continue;
            String valStr = hubMeds[i] > 0 ? ("$" + fmtK(hubMeds[i]) + " · " + hubCnts[i]) : (hubCnts[i] + " roles");
            int hubCol = i == 3 ? colEmerald() : (i == 0 ? colSapphire() : (i == 1 ? colGold() : colSlate()));
            body.addView(barRow(hubNames[i], hubMeds[i] > 0 ? (hubMeds[i] / (float) maxHubMed) : 0.2f,
                valStr, hubCol, null));
        }
        if (remoteOnlyFilter) {
            TextView offRem = text("Showing Remote-only · Show onsite hubs  ›", 12.5f, colSapphire(), true);
            offRem.setPadding(0, dp(8), 0, dp(2));
            offRem.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    haptics.tick(v); remoteOnlyFilter = false; insightsCacheKey = "";
                    saveFilters(); rebuildCategoryChips(); render(); renderInsightsTab();
                }
            });
            body.addView(offRem);
        }

        // 3. Skills Commanding a Pay Lift
        List<Object[]> liftList = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> e : skSalMap.entrySet()) {
            if (e.getValue().size() < 10) continue;
            Collections.sort(e.getValue());
            int med = e.getValue().get(e.getValue().size() / 2);
            liftList.add(new Object[]{e.getKey(), med, med - overallMed, e.getValue().size()});
        }
        Collections.sort(liftList, new Comparator<Object[]>() {
            public int compare(Object[] a, Object[] b) { return Integer.compare((Integer) b[2], (Integer) a[2]); }
        });
        if (!liftList.isEmpty()) {
            body.addView(editorialDivider());
            body.addView(editorialSectionHeader("Skills Commanding a Pay Lift",
                "Median delta vs $" + fmtK(overallMed) + " market base · Tap to filter", null));
            for (int i = 0; i < Math.min(7, liftList.size()); i++) {
                final String sk = (String) liftList.get(i)[0];
                int med = (Integer) liftList.get(i)[1], lift = (Integer) liftList.get(i)[2];
                String val = (lift >= 0 ? "+$" : "-$") + fmtK(Math.abs(lift)) + " ($" + fmtK(med) + ")";
                body.addView(barRow(sk, Math.min(1f, med / 270000f), val, lift >= 0 ? colEmerald() : colSlate(), new Runnable() {
                    public void run() { jumpToRadarSearch(sk); }
                }));
            }
        }

        // 4. 14-Day Hiring Surge
        if (!surgeMap.isEmpty()) {
            body.addView(editorialDivider());
            List<Map.Entry<String, Integer>> surgeList = new ArrayList<>(surgeMap.entrySet());
            Collections.sort(surgeList, new Comparator<Map.Entry<String, Integer>>() {
                public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                    return Integer.compare(b.getValue(), a.getValue());
                }
            });
            body.addView(editorialSectionHeader("14-Day Hiring Surge", "Employers accelerating new engineering roles", null));
            int sMax = Math.max(1, surgeList.get(0).getValue());
            for (int i = 0; i < Math.min(6, surgeList.size()); i++) {
                final String co = surgeList.get(i).getKey();
                int cnt = surgeList.get(i).getValue();
                body.addView(barRow(co, cnt / (float) sMax, "+" + cnt + " new", colGold(), new Runnable() {
                    public void run() { jumpToRadarSearch(co); }
                }));
            }
        }
    }

    private void renderCountSection(LinearLayout body, String title, List<Lead> pool,
                                    final boolean byCompany, int color, int limit) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Lead l : pool) {
            String key = byCompany ? l.company : l.source;
            if (empty(key)) continue;
            counts.put(key, counts.getOrDefault(key, 0) + 1);
        }
        List<Map.Entry<String, Integer>> list = new ArrayList<>(counts.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                return Integer.compare(b.getValue(), a.getValue());
            }
        });
        if (list.isEmpty()) return;
        insightSection(body, title);
        int max = list.get(0).getValue();
        for (int i = 0; i < Math.min(limit, list.size()); i++) {
            final Map.Entry<String, Integer> e = list.get(i);
            body.addView(barRow(e.getKey(), e.getValue() / (float) max,
                String.valueOf(e.getValue()), color,
                byCompany ? new Runnable() { public void run() { jumpToRadarSearch(e.getKey()); } } : null));
        }
    }

    private void insightSection(LinearLayout body, String title) {
        TextView t = sectionLabel(title);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(22);
        lp.bottomMargin = dp(4);
        body.addView(t, lp);
    }

    private View barRow(String label, float frac, String value, int color, final Runnable onTap) {
        frac = Math.max(0.02f, Math.min(1f, frac));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(32));
        row.setLayoutParams(rlp);
        if (onTap != null) {
            row.setBackground(ripple(panel(0x00000000, 0x00000000, dp(8), 0), dp(8), Art.alpha(color, 0x26)));
            row.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { haptics.tick(v); onTap.run(); }
            });
        }
        TextView lbl = text(label, 13, MUTED, false);
        lbl.setMaxLines(1);
        lbl.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f));

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(panel(BAR_TRACK, 0, dp(3), 0));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(6), 1.55f);
        tlp.leftMargin = dp(8);
        row.addView(track, tlp);
        View fill = new View(this);
        fill.setBackground(panel(color, 0, dp(3), 0));
        track.addView(fill, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, frac));
        track.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f - frac));

        TextView val = text(value, 11.5f, INK, true);
        val.setSingleLine(true);
        val.setGravity(Gravity.RIGHT);
        val.setMinWidth(dp(40));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vlp.leftMargin = dp(8);
        row.addView(val, vlp);
        return row;
    }

    // ----------------------------------------------------------- misc ----

    private static final Map<String, String> LEVELS_SLUGS = new java.util.HashMap<>();
    static {
        String[][] pairs = {
            {"stripe", "stripe"}, {"openai", "openai"}, {"anthropic", "anthropic"}, {"databricks", "databricks"},
            {"cloudflare", "cloudflare"}, {"anduril", "anduril-industries"}, {"anduril industries", "anduril-industries"},
            {"roblox", "roblox"}, {"waymo", "waymo"}, {"zscaler", "zscaler"}, {"zoox", "zoox"},
            {"okta", "okta"}, {"verkada", "verkada"}, {"mongodb", "mongodb"}, {"gitlab", "gitlab"},
            {"elastic", "elastic"}, {"coinbase", "coinbase"}, {"datadog", "datadog"}, {"palantir", "palantir"},
            {"nuro", "nuro"}, {"scale ai", "scale-ai"}, {"scale", "scale-ai"}, {"pinterest", "pinterest"},
            {"grafana labs", "grafana-labs"}, {"grafana", "grafana-labs"}, {"riot games", "riot-games"},
            {"reddit", "reddit"}, {"amazon", "amazon"}, {"affirm", "affirm"}, {"perplexity", "perplexity-ai"},
            {"perplexity ai", "perplexity-ai"}, {"figma", "figma"}, {"airbnb", "airbnb"}, {"doordash", "doordash"},
            {"lyft", "lyft"}, {"instacart", "instacart"}, {"dropbox", "dropbox"}, {"twilio", "twilio"},
            {"asana", "asana"}, {"duolingo", "duolingo"}, {"hubspot", "hubspot"}, {"zendesk", "zendesk"},
            {"docusign", "docusign"}, {"notion", "notion"}, {"rippling", "rippling"}, {"crowdstrike", "crowdstrike"},
            {"rivian", "rivian"}, {"microsoft", "microsoft"}, {"netflix", "netflix"}, {"nvidia", "nvidia"},
            {"salesforce", "salesforce"}, {"adobe", "adobe"}, {"google", "google"}, {"alphabet", "google"},
            {"apple", "apple"}, {"meta", "facebook"}, {"facebook", "facebook"}, {"uber", "uber"},
            {"spotify", "spotify"}, {"robinhood", "robinhood"}, {"plaid", "plaid"}, {"brex", "brex"},
            {"ramp", "ramp"}, {"gusto", "gusto"}, {"chime", "chime"}, {"sofi", "sofi"},
            {"klaviyo", "klaviyo"}, {"samsara", "samsara"}, {"rubrik", "rubrik"}, {"fivetran", "fivetran"},
            {"toast", "toast"}, {"squarespace", "squarespace"}, {"fastly", "fastly"}, {"workato", "workato"},
            {"cockroach labs", "cockroach-labs"}, {"circleci", "circleci"}, {"hex", "hex"}, {"linear", "linear"},
            {"vercel", "vercel"}, {"canva", "canva"}, {"vanta", "vanta"}, {"character.ai", "characterai"},
            {"characterai", "characterai"}, {"elevenlabs", "elevenlabs"}, {"wealthfront", "wealthfront"},
            {"discord", "discord"}, {"cribl", "cribl"}, {"crusoe", "crusoe-energy"}, {"block", "block"},
            {"square", "block"}, {"x", "twitter"}, {"twitter", "twitter"}, {"snap", "snap"}, {"snowflake", "snowflake"},
            {"confluent", "confluent"}, {"hashicorp", "hashicorp"}, {"servicenow", "servicenow"}, {"splunk", "splunk"},
            {"workday", "workday"}, {"intuit", "intuit"}, {"paypal", "paypal"}, {"linkedin", "linkedin"},
            {"shopify", "shopify"}, {"atlassian", "atlassian"}, {"slack", "slack"}, {"zoom", "zoom"},
            {"box", "box"}, {"sentry", "sentry"}, {"retool", "retool"}, {"deel", "deel"}, {"glean", "glean"},
            {"cohere", "cohere"}, {"applied intuition", "applied-intuition"}, {"flexport", "flexport"},
            {"benchling", "benchling"}, {"netlify", "netlify"}, {"whoop", "whoop"}
        };
        for (String[] p : pairs) LEVELS_SLUGS.put(p[0], p[1]);
    }

    private static String cleanCompanyName(String name) {
        if (name == null) return "";
        return name.replaceAll("(?i)\\b(inc\\.?|llc\\.?|corp\\.?|ltd\\.?|co\\.?|technologies|technology)\\b", "")
            .replaceAll("\\s+", " ").trim();
    }

    private static String buildLevelsUrl(String company) {
        String raw = company == null ? "" : company.trim();
        String key = raw.toLowerCase(Locale.US);
        String clean = cleanCompanyName(raw);
        String slug = LEVELS_SLUGS.get(key);
        if (slug == null) slug = LEVELS_SLUGS.get(clean.toLowerCase(Locale.US));
        if (slug != null) return "https://www.levels.fyi/companies/" + slug + "/salaries/software-engineer";
        try {
            return "https://www.levels.fyi/t/software-engineer?search=" + URLEncoder.encode(clean.isEmpty() ? raw : clean, "UTF-8");
        } catch (Exception e) {
            return "https://www.levels.fyi/t/software-engineer";
        }
    }

    private static String buildH1bUrl(String company) {
        String clean = cleanCompanyName(company);
        String q = clean.isEmpty() ? (company == null ? "" : company.trim()) : clean;
        try {
            return "https://h1bdata.info/index.php?em=" + URLEncoder.encode(q, "UTF-8") + "&job=&city=&year=All+Years";
        } catch (Exception e) {
            return "https://h1bdata.info/";
        }
    }

    private void openUrl(String url) {
        if (empty(url)) return;
        String trimmed = url.trim();
        if (!(trimmed.startsWith("http://") || trimmed.startsWith("https://"))) {
            Toast.makeText(this, "Invalid opportunity link", Toast.LENGTH_SHORT).show();
            return;
        }
        if (trimmed.startsWith("http://")) trimmed = "https://" + trimmed.substring(7);
        if (trimmed.toLowerCase(Locale.US).startsWith("https://jobs.ashbyhq.com/posthog/")) {
            trimmed = "https://posthog.com/careers";
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)));
        } catch (Exception e) {
            Toast.makeText(this, "No app available to open link", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadCachedLeadsAsync() {
        new Thread(new Runnable() {
            public void run() {
                File f = new File(getFilesDir(), "leads-cache.json");
                if (!f.exists() || f.length() == 0) return;
                final List<Lead> cached = new ArrayList<>();
                try (android.util.JsonReader jr = new android.util.JsonReader(
                        new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8), 65536))) {
                    jr.beginArray();
                    long nowMs = System.currentTimeMillis();
                    while (jr.hasNext()) {
                        Lead l = new Lead();
                        boolean hasFastMeta = false;
                        int cacheV = 1;
                        jr.beginObject();
                        while (jr.hasNext()) {
                            String k = jr.nextName();
                            if (jr.peek() == android.util.JsonToken.NULL) { jr.skipValue(); continue; }
                            switch (k) {
                                case "cacheV": cacheV = jr.nextInt(); break;
                                case "id": l.id = jr.nextString(); break;
                                case "type": l.type = jr.nextString(); break;
                                case "source": l.source = jr.nextString(); break;
                                case "title": l.title = jr.nextString(); break;
                                case "company": l.company = jr.nextString(); break;
                                case "url": l.url = jr.nextString(); break;
                                case "meta": l.meta = jr.nextString(); break;
                                case "description": l.description = jr.nextString(); break;
                                case "date": l.date = jr.nextString(); break;
                                case "postedAt": l.postedAt = jr.nextLong(); break;
                                case "payText": l.payText = jr.nextString(); break;
                                case "payAmount": l.payAmount = jr.nextInt(); break;
                                case "payMin": l.payMin = jr.nextInt(); break;
                                case "payMax": l.payMax = jr.nextInt(); break;
                                case "minYoe": l.minYoe = jr.nextInt(); break;
                                case "maxYoe": l.maxYoe = jr.nextInt(); break;
                                case "expLevel": l.expLevel = jr.nextString(); break;
                                case "annualBonus": l.annualBonus = jr.nextString(); break;
                                case "signOnBonus": l.signOnBonus = jr.nextString(); break;
                                case "equityInfo": l.equityInfo = jr.nextString(); break;
                                case "perksInfo": l.perksInfo = jr.nextString(); break;
                                case "realTalk": l.realTalk = jr.nextString(); break;
                                case "redFlags": l.redFlags = jr.nextString(); break;
                                case "highlights": l.highlights = jr.nextString(); break;
                                case "usEligible": l.usEligible = jr.nextBoolean(); break;
                                case "employmentType": l.employmentType = jr.nextString(); break;
                                case "bonusIsEst": l.bonusIsEst = jr.nextBoolean(); break;
                                case "signOnIsEst": l.signOnIsEst = jr.nextBoolean(); break;
                                case "equityIsEst": l.equityIsEst = jr.nextBoolean(); break;
                                case "seniorRole": l.seniorRole = jr.nextBoolean(); break;
                                case "irrelevantRole": l.irrelevantRole = jr.nextBoolean(); break;
                                case "junk": l.junk = jr.nextBoolean(); break;
                                case "baseMid": l.baseMid = jr.nextInt(); hasFastMeta = true; break;
                                case "totalCompEst": l.totalCompEst = jr.nextInt(); break;
                                case "isRemote": l.isRemote = jr.nextBoolean(); break;
                                case "usExplicit": l.usExplicit = jr.nextBoolean(); break;
                                case "roleLevel": l.roleLevel = jr.nextString(); break;
                                case "roleTrack": l.roleTrack = jr.nextString(); break;
                                case "techStack": l.techStack = jr.nextString(); break;
                                case "equityEst": l.equityEst = jr.nextInt(); break;
                                case "bonusEst": l.bonusEst = jr.nextInt(); break;
                                default: jr.skipValue(); break;
                            }
                        }
                        jr.endObject();
                        l.irrelevantRole = isIrrelevantGig(l);
                        l.isJustPosted = l.postedAt > 0 && (nowMs - l.postedAt) <= 72L * 3600000L;
                        if (!hasFastMeta) extractCompAndWorkMetadata(l);
                        if (!empty(l.id) && !empty(l.url)) cached.add(l);
                    }
                    jr.endArray();
                    if (!cached.isEmpty() && !destroyed) {
                        main.post(new Runnable() {
                            public void run() {
                                if (destroyed || isFinishing()) return;
                                if (allLeads.isEmpty()) {
                                    allLeads.addAll(cached);
                                    status.setText(cached.size() + " cached leads · syncing…");
                                    updateBottomNavVisuals();
                                    rescoreAndRender();
                                    if ("insights".equals(activeTab)) renderInsightsTab();
                                    syncWithWebAsync();
                                }
                            }
                        });
                    }
                } catch (Exception ignored) {}
            }
        }, "CacheLoad").start();
    }

    private String normalizeSyncUrl(String u) {
        if (empty(u)) return "";
        try {
            java.net.URI uri = new java.net.URI(u.trim());
            String scheme = uri.getScheme() == null ? "https" : uri.getScheme().toLowerCase(Locale.US);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.US);
            String path = uri.getPath() == null ? "" : uri.getPath().replaceAll("/+$", "");
            String q = uri.getQuery();
            StringBuilder kept = new StringBuilder();
            if (!empty(q)) {
                String[] parts = q.split("&");
                java.util.Arrays.sort(parts);
                for (String part : parts) {
                    String low = part.toLowerCase(Locale.US);
                    if (low.startsWith("utm_") || low.startsWith("ref=") || low.startsWith("source=")) continue;
                    if (kept.length() > 0) kept.append("&");
                    kept.append(part);
                }
            }
            return scheme + "://" + host + path + (kept.length() > 0 ? "?" + kept : "");
        } catch (Exception e) {
            return u.trim().toLowerCase(Locale.US).replaceAll("/+$", "");
        }
    }

    /** Two-way URL-keyed sync with Desktop Web Terminal (tries USB 127.0.0.1:4321 first, then LAN Wi-Fi). */
    private void syncWithWebAsync() {
        if (destroyed || !syncingNow.compareAndSet(false, true)) return;
        final List<Lead> snap = new ArrayList<>(allLeads);
        final Set<String> savedSnap = new HashSet<>(saved);
        final Map<String, String> stageSnap = new LinkedHashMap<>(leadStage);
        final Set<String> seenSnap = new HashSet<>(seen);
        final Set<String> hiddenSnap = new HashSet<>(hidden);
        final Map<String, String> notesSnap = new LinkedHashMap<>(leadNotes);
        final String lanBase = syncServerUrl;

        bgIo.execute(new Runnable() {
            public void run() {
                try {
                    Map<String, String> idToUrl = new LinkedHashMap<>();
                    final Map<String, String> urlToId = new LinkedHashMap<>();
                    for (Lead l : snap) {
                        String nu = normalizeSyncUrl(l.url);
                        if (!nu.isEmpty()) {
                            idToUrl.put(l.id, nu);
                            urlToId.put(nu, l.id);
                        }
                    }
                    JSONObject payload = new JSONObject();
                    JSONObject savedByUrl = new JSONObject();
                    for (String id : savedSnap) {
                        String nu = idToUrl.get(id);
                        if (nu != null) savedByUrl.put(nu, stageSnap.containsKey(id) ? stageSnap.get(id) : "saved");
                    }
                    JSONObject viewedByUrl = new JSONObject();
                    long now = System.currentTimeMillis();
                    for (String id : seenSnap) {
                        String nu = idToUrl.get(id);
                        if (nu != null) viewedByUrl.put(nu, now);
                    }
                    for (String nu : new HashSet<>(seenUrls)) {
                        if (!empty(nu)) viewedByUrl.put(nu, now);
                    }
                    JSONObject hiddenByUrl = new JSONObject();
                    for (String id : hiddenSnap) {
                        String nu = idToUrl.get(id);
                        if (nu != null) hiddenByUrl.put(nu, true);
                    }
                    JSONObject notesByUrl = new JSONObject();
                    for (Map.Entry<String, String> e : notesSnap.entrySet()) {
                        String nu = idToUrl.get(e.getKey());
                        if (nu != null && !empty(e.getValue())) notesByUrl.put(nu, e.getValue());
                    }
                    payload.put("savedByUrl", savedByUrl);
                    payload.put("viewedByUrl", viewedByUrl);
                    payload.put("hiddenByUrl", hiddenByUrl);
                    payload.put("notesByUrl", notesByUrl);

                    String[] endpoints = {lanBase + "/api/sync", "http://127.0.0.1:4321/api/sync"};
                    String respText = null;
                    String usedHost = "";
                    byte[] bodyBytes = payload.toString().getBytes(StandardCharsets.UTF_8);
                    for (int i = 0; i < endpoints.length; i++) {
                        try {
                            HttpURLConnection c = (HttpURLConnection) new java.net.URL(endpoints[i]).openConnection();
                            c.setRequestMethod("POST");
                            c.setDoOutput(true);
                            c.setConnectTimeout(i == 0 ? 2500 : 1000);
                            c.setReadTimeout(3500);
                            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                            try (java.io.OutputStream os = c.getOutputStream()) { os.write(bodyBytes); }
                            if (c.getResponseCode() == 200) {
                                try (InputStream is = c.getInputStream()) {
                                    java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
                                    byte[] buf = new byte[4096];
                                    int n;
                                    while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
                                    respText = baos.toString("UTF-8");
                                    usedHost = i == 0 ? "Wi-Fi" : "USB";
                                    break;
                                }
                            }
                        } catch (Exception ignored) {}
                    }
                    if (respText == null) {
                        lastSyncLabel = "Desktop server offline (start Web Terminal to sync)";
                        return;
                    }
                    final JSONObject merged = new JSONObject(respText);
                    final String via = usedHost;
                    main.post(new Runnable() {
                        public void run() {
                            if (destroyed || isFinishing()) return;
                            boolean changed = false;
                            JSONObject sObj = merged.optJSONObject("savedByUrl");
                            if (sObj != null) {
                                java.util.Iterator<String> it = sObj.keys();
                                while (it.hasNext()) {
                                    String nu = it.next();
                                    String id = urlToId.get(nu);
                                    String st = sObj.optString(nu, "saved");
                                    if (id != null) {
                                        if (saved.add(id)) changed = true;
                                        if (!st.equals(leadStage.get(id))) { leadStage.put(id, st); changed = true; }
                                    }
                                }
                            }
                            JSONObject vObj = merged.optJSONObject("viewedByUrl");
                            if (vObj != null) {
                                java.util.Iterator<String> it = vObj.keys();
                                while (it.hasNext()) {
                                    String nu = it.next();
                                    if (!empty(nu) && seenUrls.add(nu)) changed = true;
                                    String id = urlToId.get(nu);
                                    if (id != null && seen.add(id)) changed = true;
                                }
                            }
                            JSONObject hObj = merged.optJSONObject("hiddenByUrl");
                            if (hObj != null) {
                                java.util.Iterator<String> it = hObj.keys();
                                while (it.hasNext()) {
                                    String id = urlToId.get(it.next());
                                    if (id != null && hidden.add(id)) changed = true;
                                }
                            }
                            JSONObject nObj = merged.optJSONObject("notesByUrl");
                            if (nObj != null) {
                                java.util.Iterator<String> it = nObj.keys();
                                while (it.hasNext()) {
                                    String nu = it.next();
                                    String id = urlToId.get(nu);
                                    String val = nObj.optString(nu, "");
                                    if (id != null && !empty(val) && empty(leadNotes.get(id))) {
                                        leadNotes.put(id, val);
                                        changed = true;
                                    }
                                }
                            }
                            lastSyncLabel = "Synced via " + via + " · " + saved.size() + " saved · " + seen.size() + " viewed";
                            if (changed) {
                                prefs.edit().putStringSet("saved", new HashSet<>(saved)).apply();
                                saveLeadStages();
                                saveLeadNotes();
                                capAndSave("seen", seen, 5000);
                                capAndSave("seenUrls", seenUrls, 5000);
                                capAndSave("hidden", hidden, 8000);
                                updateBottomNavVisuals();
                                rebuildCategoryChips();
                                render();
                                if ("viewed".equals(activeTab)) renderViewedTab();
                                if ("saved".equals(activeTab)) renderSavedTab();
                            }
                            if ("sources".equals(activeTab)) renderSourcesTab();
                        }
                    });
                } catch (Exception ignored) {
                } finally {
                    syncingNow.set(false);
                }
            }
        });
    }

    private void saveCachedLeadsAsync(final List<Lead> snapshot) {
        if (destroyed) return;
        bgIo.execute(new Runnable() {
            public void run() {
                try {
                    File tmp = new File(getFilesDir(), "leads-cache.json.tmp");
                    File dst = new File(getFilesDir(), "leads-cache.json");
                    int limit = Math.min(snapshot.size(), 35000);
                    try (android.util.JsonWriter jw = new android.util.JsonWriter(
                            new java.io.BufferedWriter(new java.io.OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8), 32768))) {
                        jw.beginArray();
                        for (int i = 0; i < limit; i++) {
                            Lead l = snapshot.get(i);
                            if (l == null) continue;
                            jw.beginObject();
                            jw.name("cacheV").value(2);
                            jw.name("id").value(l.id == null ? "" : l.id);
                            jw.name("type").value(l.type == null ? "" : l.type);
                            jw.name("source").value(l.source == null ? "" : l.source);
                            jw.name("title").value(l.title == null ? "" : l.title);
                            jw.name("company").value(l.company == null ? "" : l.company);
                            jw.name("url").value(l.url == null ? "" : l.url);
                            jw.name("meta").value(l.meta == null ? "" : l.meta);
                            String desc = l.description == null ? "" : l.description;
                            if (desc.length() > 850) desc = desc.substring(0, 850);
                            jw.name("description").value(desc);
                            jw.name("date").value(l.date == null ? "" : l.date);
                            jw.name("postedAt").value(l.postedAt);
                            jw.name("payText").value(l.payText == null ? "" : l.payText);
                            jw.name("payAmount").value(l.payAmount);
                            jw.name("payMin").value(l.payMin);
                            jw.name("payMax").value(l.payMax);
                            jw.name("minYoe").value(l.minYoe);
                            jw.name("maxYoe").value(l.maxYoe);
                            jw.name("expLevel").value(l.expLevel == null ? "" : l.expLevel);
                            jw.name("annualBonus").value(l.annualBonus == null ? "" : l.annualBonus);
                            jw.name("signOnBonus").value(l.signOnBonus == null ? "" : l.signOnBonus);
                            jw.name("equityInfo").value(l.equityInfo == null ? "" : l.equityInfo);
                            jw.name("perksInfo").value(l.perksInfo == null ? "" : l.perksInfo);
                            jw.name("realTalk").value(l.realTalk == null ? "" : l.realTalk);
                            jw.name("redFlags").value(l.redFlags == null ? "" : l.redFlags);
                            jw.name("highlights").value(l.highlights == null ? "" : l.highlights);
                            jw.name("usEligible").value(l.usEligible);
                            jw.name("employmentType").value(l.employmentType == null ? "" : l.employmentType);
                            jw.name("bonusIsEst").value(l.bonusIsEst);
                            jw.name("signOnIsEst").value(l.signOnIsEst);
                            jw.name("equityIsEst").value(l.equityIsEst);
                            jw.name("seniorRole").value(l.seniorRole);
                            jw.name("irrelevantRole").value(l.irrelevantRole);
                            jw.name("junk").value(l.junk);
                            jw.name("baseMid").value(l.baseMid);
                            jw.name("totalCompEst").value(l.totalCompEst);
                            jw.name("isRemote").value(l.isRemote);
                            jw.name("usExplicit").value(l.usExplicit);
                            jw.name("roleLevel").value(l.roleLevel == null ? "regular" : l.roleLevel);
                            jw.name("roleTrack").value(l.roleTrack == null ? "swe" : l.roleTrack);
                            jw.name("techStack").value(l.techStack == null ? "" : l.techStack);
                            jw.name("equityEst").value(l.equityEst);
                            jw.name("bonusEst").value(l.bonusEst);
                            jw.endObject();
                        }
                        jw.endArray();
                    }
                    tmp.renameTo(dst);
                } catch (Exception ignored) {}
            }
        });
    }

    private void capAndSave(String key, Set<String> set, int cap) {
        if (set.size() > cap) {
            List<String> list = new ArrayList<>(set);
            set.clear();
            set.addAll(list.subList(list.size() - cap, list.size()));
        }
        prefs.edit().putStringSet(key, new HashSet<>(set)).apply();
    }

    private List<String> skills() {
        List<String> out = new ArrayList<>();
        for (String s : skillsList) {
            s = s.toLowerCase(Locale.US).trim();
            if (s.length() > 1) out.add(s);
        }
        return out;
    }

    private void dedupe(List<Lead> leads) {
        Map<String, Lead> map = new LinkedHashMap<>();
        Map<String, Lead> byCoTitle = new LinkedHashMap<>();
        for (Lead l : leads) {
            if (empty(l.url) || !(l.url.startsWith("http://") || l.url.startsWith("https://"))) continue;
            Lead cur = map.get(l.id);
            if (cur != null) {
                if (l.postedAt > 0 && (cur.postedAt == 0 || l.postedAt < cur.postedAt)) cur.postedAt = l.postedAt;
                continue;
            }
            // Cross-source dedupe by normalized (company + title + location) so distinct city/team reqs are preserved!
            String co = l.company == null ? "" : l.company.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "");
            String ti = l.title == null ? "" : l.title.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "");
            String lc = l.meta == null ? "" : l.meta.toLowerCase(Locale.US).replaceAll("[^a-z0-9]", "");
            if (lc.length() > 20) lc = lc.substring(0, 20);
            String key = (co.length() >= 2 && ti.length() >= 6) ? (co + "|" + ti + "|" + lc) : "";
            if (!key.isEmpty() && byCoTitle.containsKey(key)) {
                Lead ex = byCoTitle.get(key);
                int lRich = (l.baseMid > 0 ? 2 : 0) + (l.equityEst > 0 ? 1 : 0);
                int eRich = (ex.baseMid > 0 ? 2 : 0) + (ex.equityEst > 0 ? 1 : 0);
                if (lRich > eRich || (lRich == eRich && l.baseMid > ex.baseMid)) {
                    map.remove(ex.id);
                    map.put(l.id, l);
                    byCoTitle.put(key, l);
                }
                continue;
            }
            map.put(l.id, l);
            if (!key.isEmpty()) byCoTitle.put(key, l);
        }
        leads.clear();
        leads.addAll(map.values());
    }

    private int freshness(long when) {
        if (when <= 0) return 4;
        long age = System.currentTimeMillis() - when;
        long day = 24L * 60L * 60L * 1000L;
        if (age < day) return 18;
        if (age < day * 3) return 14;
        if (age < day * 7) return 10;
        if (age < day * 21) return 6;
        return 2;
    }

    private String postedLabel(long when) {
        if (when <= 0) return "unknown";
        long age = Math.max(0, System.currentTimeMillis() - when);
        long min = 60L * 1000L, hour = 60L * min, day = 24L * hour;
        if (age < min) return "just now";
        if (age < hour) return (age / min) + "m ago";
        if (age < day) return (age / hour) + "h ago";
        long days = age / day;
        if (days == 1) return "yesterday";
        if (days < 30) return days + "d ago";
        long months = days / 30;
        return months == 1 ? "1mo ago" : months + "mo ago";
    }

    private long parseTime(String s) {
        if (empty(s)) return 0;
        String t = s.trim();
        if (t.matches("\\d{10,13}")) {
            long v = Long.parseLong(t);
            return t.length() <= 10 ? v * 1000L : v;
        }
        String[] patterns = new String[]{
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss z",
            "M/d/yyyy h:mm:ss a",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd"
        };
        for (String p : patterns) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(p, Locale.US);
                f.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = f.parse(t);
                if (d != null) return d.getTime();
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private String isoFrom(long t) {
        if (t <= 0) return "";
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        return f.format(new Date(t));
    }

    private String displayPay(Lead l) {
        if ("bounty".equals(l.type) || "oss".equals(l.type)) {
            return !empty(l.payText) ? l.payText : (l.payAmount >= 50 ? ("$" + fmtNum(l.payAmount)) : "");
        }
        if (l.payMin >= 45000 && l.payMax > l.payMin) return "$" + fmtK(l.payMin) + " – $" + fmtK(l.payMax);
        if (l.baseMid >= 45000) return "$" + fmtK(l.baseMid) + "/yr";
        return "";
    }

    // Words that mean a nearby $ figure is NOT personal pay.
    private static final String[] PAY_ANTI_CONTEXT = {
        "billion", "valuation", "funding", "raised", "raise", "market cap", "market-cap",
        "arr", "revenue", "funded", "seed round", "series a", "series b", "investment",
        "budget", "grant pool", "tvl", "volume", "fee", "donation", "treasury"
    };
    // Words that confirm a nearby $ figure IS pay.
    private static final String[] PAY_PRO_CONTEXT = {
        "salary", "compensation", "comp ", "pay", "rate", "bounty", "reward", "/yr", "/year",
        "per year", "/hr", "/hour", "per hour", "annually", "annual", "ote", "base "
    };

    /** Score all money candidates by surrounding context; return the best, not the first. */
    private String extractPayText(String text) {
        if (empty(text)) return "";
        String cleaned = clean(text);
        String low = cleaned.toLowerCase(Locale.US);
        Matcher m = RX_MONEY_CANDIDATE.matcher(cleaned);
        String best = null;
        int bestScore = Integer.MIN_VALUE;
        while (m.find()) {
            String candidate = clean(m.group(0)).replaceAll("[,.;:]+$", "").trim();
            int amount = parsePayAmount(candidate);
            if (amount <= 0) continue; // implausible / unparseable / capped
            String ctx = low.substring(Math.max(0, m.start() - 60),
                Math.min(low.length(), m.end() + 60));
            String near = low.substring(Math.max(0, m.start() - 26),
                Math.min(low.length(), m.end() + 26));
            int score = 0;
            for (String w : PAY_ANTI_CONTEXT) if (ctx.contains(w)) score -= 50;
            if (near.contains("bonus") || near.contains("sign-on") || near.contains("sign on") || near.contains("signing")
                    || near.contains("stipend") || near.contains("relocation") || near.contains("equity")
                    || near.contains("rsu") || near.contains("stock") || near.contains("grant")) score -= 25;
            for (String w : PAY_PRO_CONTEXT) if (ctx.contains(w)) score += 12;
            if (ctx.contains("base salary") || ctx.contains("base pay") || ctx.contains("salary range") || ctx.contains("annual base")) score += 10;
            if (RX_HAS_RANGE.matcher(candidate).matches()) score += 8;   // ranges are usually salary
            if (ctx.contains("/") || ctx.contains("per ")) score += 6; // has a period unit
            if (score > bestScore) { bestScore = score; best = candidate; }
        }
        return bestScore >= 0 && best != null ? best : "";
    }

    private int parsePayAmount(String text) {
        if (empty(text)) return 0;
        String lower = text.toLowerCase(Locale.US);
        boolean hasCurrency = lower.contains("$") || lower.contains("€") || lower.contains("£");
        if (lower.contains("%") && !hasCurrency) return 0;
        boolean hourly = lower.contains("/hr") || lower.contains("per hour") || lower.contains("/hour");
        boolean monthly = lower.contains("/mo") || lower.contains("per month") || lower.contains("/month");
        Matcher m = RX_MONEY_TOKEN.matcher(text.replace(",", ""));
        List<Integer> vals = new ArrayList<>();
        int best = 0;
        while (m.find()) {
            float v;
            try { v = Float.parseFloat(m.group(1)); } catch (Exception e) { continue; }
            String suffix = m.group(2);
            if ("k".equalsIgnoreCase(suffix)) v *= 1000f;
            else if ("m".equalsIgnoreCase(suffix)) v *= 1000000f;
            int amount = Math.round(v);
            if (hourly && amount > 0 && amount < 500) amount *= 2000;
            else if (monthly && amount > 0 && amount < 60000) amount *= 12;
            if (amount > 0 && amount <= 3_000_000) vals.add(amount);
            if (amount > best) best = amount;
        }
        if (vals.size() >= 2 && vals.get(0) >= 30000 && vals.get(1) >= 30000) {
            int mid = Math.round((vals.get(0) + vals.get(1)) / 2f);
            if (mid <= 3_000_000) return mid;
        }
        if (best < 25 && hasCurrency) return 0;
        // Implausible as personal pay (funding rounds, market caps, totals) — reject.
        if (best > 3_000_000) return 0;
        return best;
    }

    /** Set pay from structured min/max/currency/period fields when present (USD only). */
    private void applyStructuredSalary(Lead l, double min, double max, String currency, String period) {
        long lo = Math.round(min), hi = Math.round(max);
        if (lo <= 0 && hi <= 0) return;
        String u = currency == null ? "" : currency.trim().toUpperCase(Locale.US);
        if (!u.isEmpty() && !u.equals("USD") && !u.equals("$") && !u.equals("US$")) {
            l.nonUsdCurrency = true;
            return;
        }
        String sym = "$";
        String per = periodSuffix(period);
        String txt;
        if (lo > 0 && hi > 0 && hi != lo) txt = sym + fmtNum(lo) + " - " + sym + fmtNum(hi) + per;
        else txt = sym + fmtNum(hi > 0 ? hi : lo) + per;
        l.payText = txt;
        long base = hi > 0 ? hi : lo;
        l.payAmount = (int) Math.min(Integer.MAX_VALUE, annualize(base, period));
    }

    private long annualize(long amount, String period) {
        String p = period == null ? "" : period.toLowerCase(Locale.US);
        if (p.contains("hour")) return amount * 2000L;
        if (p.contains("day")) return amount * 250L;
        if (p.contains("week")) return amount * 50L;
        if (p.contains("month")) return amount * 12L;
        return amount; // yearly/annual/unknown
    }

    private String periodSuffix(String period) {
        String p = period == null ? "" : period.toLowerCase(Locale.US);
        if (p.contains("hour")) return "/hr";
        if (p.contains("day")) return "/day";
        if (p.contains("week")) return "/wk";
        if (p.contains("month")) return "/mo";
        if (p.contains("year") || p.contains("annual")) return "/yr";
        return "";
    }

    private String fmtNum(long n) {
        if (n >= 1000 && n % 1000 == 0 && n < 1000000) return (n / 1000) + "k";
        return String.format(Locale.US, "%,d", n);
    }

    private boolean isSeniorRole(Lead l) {
        if (!"gig".equals(l.type)) return false;
        String t = (l.title + " " + l.meta).toLowerCase(Locale.US);
        return t.contains("senior") || t.contains("sr.") || t.contains("sr ")
            || t.contains("staff") || t.contains("principal") || t.contains("lead")
            || t.contains("manager") || t.contains("director") || t.contains("head of")
            || t.contains("architect");
    }

    private boolean isIrrelevantGig(Lead l) {
        return "gig".equals(l.type) && TitleFilter.isIrrelevantGigTitle(l.title);
    }

    private int typeColor(String type) {
        if ("bug".equals(type)) return BUG;
        if ("oss".equals(type)) return OSS;
        return GIG;
    }

    private String typeGlyphKind(String kind) {
        if ("bug".equals(kind)) return "bug";
        if ("oss".equals(kind)) return "code";
        return "bolt";
    }

    private String repoName(String repositoryUrl) {
        if (empty(repositoryUrl)) return "GitHub";
        int i = repositoryUrl.indexOf("/repos/");
        if (i >= 0) return repositoryUrl.substring(i + 7);
        return repositoryUrl;
    }

    private String shortHost(String url) {
        try {
            String h = new URL(url).getHost();
            return h.startsWith("www.") ? h.substring(4) : h;
        } catch (Exception e) { return url; }
    }

    /** Skip corporate PR boilerplate intros and extract the first real role/responsibilities excerpt. */
    private String usefulSnippet(String s) {
        if (empty(s)) return "";
        if (s.contains("<") && s.contains(">")) {
            s = htmlToPlainText(s);
        }
        String[] paras = s.replace("\r\n", "\n").split("\\n\\s*\\n|\\n");
        String[] fluff = {
            "who are we", "about us", "about the company", "is on a mission", "our mission", "'s mission",
            "is a community", "headquarters:", "ready to do", "founded in", "we are a ",
            "we're a ", "equal opportunity", "at the forefront", "join us on our mission",
            "why should you join", "why join us", "company overview", "who we are"
        };
        StringBuilder picked = new StringBuilder();
        for (String rawP : paras) {
            String p = rawP.replaceAll("\\s+", " ").trim();
            if (p.length() < 36) continue;
            String low = p.toLowerCase(Locale.US);
            boolean isFluff = false;
            for (String f : fluff) {
                if (low.contains(f)) { isFluff = true; break; }
            }
            if (isFluff) continue;
            if (picked.length() > 0) picked.append(" ");
            picked.append(p);
            if (picked.length() >= 190) break;
        }
        String out = picked.length() >= 36 ? picked.toString().trim() : s.replaceAll("\\s+", " ").trim();
        if (out.length() <= 210) return out;
        int cut = out.lastIndexOf(' ', 210);
        if (cut < 130) cut = 210;
        return out.substring(0, cut).replaceAll("[\\s,;:.\\-]+$", "") + "…";
    }

    private boolean hasPay(Lead l) {
        if (l == null) return false;
        if ("bounty".equals(l.type) || "oss".equals(l.type)) return l.payAmount >= 50 || !empty(l.payText);
        return l.baseMid >= 45000;
    }

    private String htmlToPlainText(String html) {
        if (html == null) return "";
        String s = html.contains("&lt;") ? decodeEntities(html) : html;
        s = s.replaceAll("(?i)<\\s*br\\s*/?\\s*>", "\n");
        s = s.replaceAll("(?i)</\\s*p\\s*>", "\n\n");
        s = s.replaceAll("(?i)<\\s*p[^>]*>", "");
        s = s.replaceAll("(?i)</\\s*h[1-6]\\s*>", "\n\n");
        s = s.replaceAll("(?i)<\\s*h[1-6][^>]*>", "\n\n");
        s = s.replaceAll("(?i)<\\s*li[^>]*>", "\n- ");
        s = s.replaceAll("(?i)</\\s*li\\s*>", "");
        s = s.replaceAll("(?i)</\\s*(ul|ol)\\s*>", "\n");
        s = s.replaceAll("(?i)<\\s*(ul|ol)[^>]*>", "\n");
        s = s.replaceAll("(?i)<\\s*/?\\s*(strong|b|em|i)[^>]*>", "");
        s = s.replaceAll("<[^>]+>", " ");
        return normalizeBody(decodeEntities(s));
    }

    private String markdownToPlainText(String md) {
        if (md == null) return "";
        String s = md.replace("\r\n", "\n");
        s = s.replaceAll("(?m)^#{1,6}\\s*", "");
        s = s.replaceAll("(?m)^\\s*[-*+]\\s+", "- ");
        s = s.replaceAll("(?m)^\\s*\\d+\\.\\s+", "- ");
        s = s.replaceAll("`([^`]+)`", "$1");
        s = s.replaceAll("\\*\\*([^*]+)\\*\\*", "$1");
        s = s.replaceAll("\\[([^\\]]+)\\]\\(([^\\)]+)\\)", "$1 ($2)");
        return normalizeBody(decodeEntities(s));
    }

    private String normalizeBody(String s) {
        if (s == null) return "";
        s = s.replace('\t', ' ');
        s = s.replaceAll("[ \\x0B\\f\\r]+", " ");
        s = s.replaceAll("(\\w)\\s+([’'](?:s|t|re|ve|ll|d|m)\\b)", "$1$2");
        s = s.replaceAll(" +([,.;:!?])", "$1");
        s = s.replaceAll(" *\\n *", "\n");
        s = s.replaceAll("\\n{3,}", "\n\n");
        return s.trim();
    }

    private String clean(String s) {
        if (s == null) return "";
        return decodeEntities(s.replaceAll("<[^>]+>", " "))
            .replace("�", "")          // drop mangled/undecodable chars
            .replaceAll("[\\p{Cntrl}&&[^\n\t]]", "")
            .replaceAll("\\s+", " ").trim();
    }

    private String decodeEntities(String s) {
        if (s == null) return "";
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"")
            .replace("&apos;", "'").replace("&#39;", "'").replace("&rsquo;", "’").replace("&lsquo;", "‘")
            .replace("&rdquo;", "”").replace("&ldquo;", "“").replace("&mdash;", "—").replace("&ndash;", "–")
            .replace("&lt;", "<").replace("&gt;", ">")
            .replace("&#x2F;", "/").replace("&#47;", "/");
        // Decode any remaining numeric entities: &#1234; and &#x1F600;
        Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]+);").matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            try {
                int cp = Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16);
                m.appendReplacement(b, Matcher.quoteReplacement(new String(Character.toChars(cp))));
            } catch (Exception e) { m.appendReplacement(b, ""); }
        }
        m.appendTail(b);
        return b.toString();
    }

    private String join(List<String> items, String sep) {
        StringBuilder b = new StringBuilder();
        for (String item : items) {
            if (b.length() > 0) b.append(sep);
            b.append(item);
        }
        return b.toString();
    }

    private boolean empty(String s) { return s == null || s.trim().isEmpty(); }

    // ----------------------------------------------- haptics + anims ----

    private void tap(View v) {
        if (haptics != null) haptics.tick(v);
        RadarSpring.pop(v, 0.92f);
    }

    private void confirmTap(View v) {
        if (haptics != null) haptics.swipeArm(v);
        RadarSpring.pop(v, 0.90f);
    }

    private void pulse(final View v) {
        v.animate().alpha(0.35f).setDuration(800).withEndAction(new Runnable() {
            public void run() {
                v.animate().alpha(1f).setDuration(800).withEndAction(new Runnable() {
                    public void run() { if (v.isAttachedToWindow()) pulse(v); }
                }).start();
            }
        }).start();
    }

    private void spinRefresh(boolean on) {
        if (refreshIcon == null) return;
        if (on) {
            ValueAnimator a = ValueAnimator.ofFloat(0f, 360f);
            a.setDuration(800);
            a.setRepeatCount(ValueAnimator.INFINITE);
            a.setInterpolator(new LinearInterpolator());
            a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator an) {
                    refreshIcon.setRotation((Float) an.getAnimatedValue());
                }
            });
            refreshIcon.setTag(a);
            a.start();
        } else {
            Object t = refreshIcon.getTag();
            if (t instanceof ValueAnimator) ((ValueAnimator) t).cancel();
            refreshIcon.animate().rotation(0f).setDuration(160).start();
            confirmTap(refreshButton);
        }
    }

    // ----------------------------------------------------- view utils ----

    private TextView text(String value, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextColor(color);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setIncludeFontPadding(true);
        if (bold) t.setTypeface(t.getTypeface(), Typeface.BOLD);
        return t;
    }

    private void attachPressSpring(final View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View view, MotionEvent ev) {
                int a = ev.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90)
                        .setInterpolator(new DecelerateInterpolator()).start();
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(180)
                        .setInterpolator(new android.view.animation.OvershootInterpolator(1.6f)).start();
                }
                return false;
            }
        });
    }

    private TextView button(String value, boolean active) {
        TextView b = text(value, 13, active ? ON_INK : INK, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(15), 0, dp(15), 0);
        android.graphics.drawable.Drawable d = litCapsule(active);
        b.setBackground(ripple(d, dp(14), active ? 0x22000000 : 0x22FFFFFF));
        attachPressSpring(b);
        return b;
    }

    private TextView badge(String value) {
        TextView b = text(value, 11, MUTED, true);
        b.setGravity(Gravity.CENTER);
        b.setLetterSpacing(0.02f);
        b.setPadding(dp(8), dp(2), dp(8), dp(2));
        b.setBackground(panel(PANEL_2, STROKE, dp(6), 1));
        return b;
    }

    /** Primary CTA: Crisp Swiss monochrome button (White on Dark / Black on Light). */
    private TextView primaryButton(String iconName, String label) {
        TextView b = text(label, 14, ON_INK, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setCompoundDrawablePadding(dp(8));
        Icon ic = new Icon(iconName, ON_INK).density(densityF());
        ic.setBounds(0, 0, dp(16), dp(16));
        b.setCompoundDrawables(ic, null, null, null);
        b.setBackground(ripple(panel(INK, 0, dp(12), 0), dp(12), 0x22000000));
        return b;
    }

    /** A square icon-only button (returns a FrameLayout wrapping an ImageView). */
    private View iconButton(String iconName, int iconColor, int bg) {
        FrameLayout f = new FrameLayout(this);
        boolean accent = bg == ACCENT;
        GradientDrawable d = accent
            ? verticalGradient(new int[]{ACCENT_HI, ACCENT}, dp(13))
            : sheenPanel(PANEL_2, PANEL, STROKE_HI, dp(13));
        f.setBackground(ripple(d, dp(13), accent ? 0x33000000 : Art.alpha(ACCENT, 0x22)));
        f.setClickable(true);
        ImageView iv = icon(iconName, iconColor, dp(20));
        f.addView(iv, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        return f;
    }

    private String companyDomain(String company) {
        if (empty(company)) return "";
        String low = company.trim().toLowerCase(Locale.US);
        if (low.contains("stripe")) return "stripe.com";
        if (low.contains("anthropic")) return "anthropic.com";
        if (low.contains("openai")) return "openai.com";
        if (low.contains("figma")) return "figma.com";
        if (low.contains("discord")) return "discord.com";
        if (low.contains("cloudflare")) return "cloudflare.com";
        if (low.contains("databricks")) return "databricks.com";
        if (low.contains("coinbase")) return "coinbase.com";
        if (low.contains("scale")) return "scale.com";
        if (low.contains("airbnb")) return "airbnb.com";
        if (low.contains("brex")) return "brex.com";
        if (low.contains("doordash")) return "doordash.com";
        if (low.contains("robinhood")) return "robinhood.com";
        if (low.contains("vercel")) return "vercel.com";
        if (low.contains("instacart")) return "instacart.com";
        if (low.contains("lyft")) return "lyft.com";
        if (low.contains("pinterest")) return "pinterest.com";
        if (low.contains("reddit")) return "reddit.com";
        if (low.contains("roblox")) return "roblox.com";
        if (low.contains("airtable")) return "airtable.com";
        if (low.contains("dropbox")) return "dropbox.com";
        if (low.contains("gitlab")) return "gitlab.com";
        if (low.contains("datadog")) return "datadoghq.com";
        if (low.contains("mongodb")) return "mongodb.com";
        if (low.contains("linear")) return "linear.app";
        if (low.contains("ramp")) return "ramp.com";
        if (low.contains("notion")) return "notion.so";
        if (low.contains("hex")) return "hex.tech";
        if (low.contains("cursor")) return "cursor.com";
        if (low.contains("perplexity")) return "perplexity.ai";
        if (low.contains("supabase")) return "supabase.com";
        if (low.contains("plaid")) return "plaid.com";
        if (low.contains("palantir")) return "palantir.com";
        if (low.contains("spotify")) return "spotify.com";
        if (low.contains("anduril")) return "anduril.com";
        if (low.contains("waymo")) return "waymo.com";
        if (low.contains("rivian")) return "rivian.com";
        if (low.contains("betterhelp")) return "betterhelp.com";
        if (low.contains("quora")) return "quora.com";
        if (low.contains("sentry")) return "sentry.io";
        if (low.contains("tailscale")) return "tailscale.com";
        if (low.contains("wiz")) return "wiz.io";
        if (low.contains("snyk")) return "snyk.io";
        if (low.contains("pinecone")) return "pinecone.io";
        if (low.contains("amazon")) return "amazon.com";
        if (low.contains("microsoft")) return "microsoft.com";
        if (low.contains("netflix")) return "netflix.com";
        if (low.contains("nvidia")) return "nvidia.com";
        if (low.contains("salesforce")) return "salesforce.com";
        if (low.contains("adobe")) return "adobe.com";
        String slug = low.replaceAll("[^a-z0-9]", "");
        return slug.length() >= 2 ? (slug + ".com") : "";
    }

    /** Real high-res company logo with in-memory Bitmap cache and instant monogram fallback. */
    private View companyLogoView(final String company, final int sizeDp) {
        final ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        final int pad = dp(2);
        iv.setPadding(pad, pad, pad, pad);
        iv.setBackground(new Art.Avatar(empty(company) ? "?" : company, densityF()));
        final String domain = companyDomain(company);
        if (empty(domain)) return iv;
        android.graphics.Bitmap cached = logoCache.get(domain);
        if (cached != null) {
            iv.setBackground(panel(0xFFFFFFFF, STROKE, dp(sizeDp >= 22 ? 6 : 4), 1));
            iv.setImageBitmap(cached);
            return iv;
        }
        if (logoFailed.contains(domain)) return iv;
        logoPool.execute(new Runnable() {
            public void run() {
                try {
                    java.net.URL u = new java.net.URL("https://www.google.com/s2/favicons?domain=" + URLEncoder.encode(domain, "UTF-8") + "&sz=128");
                    HttpURLConnection c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(6000);
                    c.setReadTimeout(6000);
                    c.setRequestProperty("User-Agent", "OpportunityRadar/3.4");
                    if (c.getResponseCode() == 200) {
                        try (InputStream is = c.getInputStream()) {
                            final android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(is);
                            if (bmp != null && bmp.getWidth() >= 16) {
                                logoCache.put(domain, bmp);
                                main.post(new Runnable() {
                                    public void run() {
                                        if (!destroyed && iv.isAttachedToWindow()) {
                                            iv.setBackground(panel(0xFFFFFFFF, STROKE, dp(sizeDp >= 22 ? 6 : 4), 1));
                                            iv.setImageBitmap(bmp);
                                        }
                                    }
                                });
                                return;
                            }
                        }
                    }
                    logoFailed.add(domain);
                } catch (Exception ignored) {
                    logoFailed.add(domain);
                }
            }
        });
        return iv;
    }

    private ImageView icon(String name, int color, int size) {
        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        Icon ic = new Icon(name, color).density(densityF()).size(size);
        iv.setImageDrawable(ic);
        return iv;
    }

    private float densityF() {
        return getResources().getDisplayMetrics().density;
    }

    private GradientDrawable panel(int fill, int stroke, int radius, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radius);
        if (strokeWidth > 0) d.setStroke(strokeWidth, stroke);
        return d;
    }

    private GradientDrawable verticalGradient(int[] colors, int radius) {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, colors);
        d.setCornerRadius(radius);
        return d;
    }

    /** Rounded panel with a subtle top->bottom sheen, hairline stroke. */
    private GradientDrawable sheenPanel(int top, int bottom, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        d.setCornerRadius(radius);
        d.setStroke(Math.round(densityF()), stroke);
        return d;
    }

    /** A ripple wrapping a rounded background, masked to the same radius. */
    private android.graphics.drawable.Drawable ripple(android.graphics.drawable.Drawable content, int radius, int rippleColor) {
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(radius);
        return new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(rippleColor), content, mask);
    }

    private void elevate(View v, float dpVal) {
        v.setElevation(dp(dpVal));
        v.setOutlineProvider(android.view.ViewOutlineProvider.BACKGROUND);
        v.setClipToOutline(true);
    }

    private String cleanDisplayTitle(Lead l) {
        String t = l.title == null ? "" : l.title.trim();
        t = t.replace('_', ' ').replaceAll("([A-Za-z0-9])\\(", "$1 (").replaceAll("(\\b\\d+\\+?\\s*(?:years?|yrs?))([A-Z])", "$1 · $2").replaceAll("\\s{2,}", " ").trim();
        if (!empty(l.company)) {
            String co = l.company.trim();
            if (t.toLowerCase(Locale.US).startsWith(co.toLowerCase(Locale.US))) {
                String rest = t.substring(co.length()).replaceFirst("^\\s*[—–\\-:|]+\\s*", "").trim();
                if (rest.length() >= 4) return rest;
            }
        }
        return t;
    }

    private View specularTopRim() {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            lightMode
                ? new int[]{0x00FFFFFF, 0xEEFFFFFF, 0xEEFFFFFF, 0x00FFFFFF}
                : new int[]{0x00F5EFE6, 0x55F5EFE6, 0x33FFFFFF, 0x00FFFFFF});
        v.setBackground(g);
        return v;
    }

    private View lightBeamDivider() {
        View v = new View(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            lightMode
                ? new int[]{0x00000000, 0x1A0F172A, 0x1A0F172A, 0x00000000}
                : new int[]{0x00FFFFFF, Art.alpha(THEME_PRIMARY, 0x28), Art.alpha(THEME_PRIMARY, 0x28), 0x00FFFFFF});
        v.setBackground(g);
        return v;
    }

    private int matteFillColor() {
        return lightMode ? 0xFFF4F4F5 : Art.mix(0xFF18191C, BG_TOP, 0.40f);
    }

    private int matteBorderColor() {
        return lightMode ? 0xFFE4E4E7 : Art.mix(0xFF26272C, THEME_PRIMARY, isNeutralMonoTheme() ? 0f : 0.16f);
    }

    private android.graphics.drawable.Drawable matteBox(boolean primary, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setCornerRadius(radiusPx);
        if (primary) {
            d.setColor(lightMode ? 0xFF111113 : 0xFFECECEE);
            d.setStroke(Math.max(1, dp(0.75f)), lightMode ? 0x22000000 : 0x33FFFFFF);
        } else {
            d.setColor(matteFillColor());
            d.setStroke(Math.max(1, dp(0.75f)), matteBorderColor());
        }
        return d;
    }

    private android.graphics.drawable.Drawable matteChip() {
        return matteBox(false, dp(8));
    }

    private android.graphics.drawable.Drawable framelessHover(int radiusDp) {
        GradientDrawable idle = new GradientDrawable();
        idle.setColor(Color.TRANSPARENT);
        idle.setCornerRadius(dp(radiusDp));
        return ripple(idle, dp(radiusDp), lightMode ? 0x16000000 : 0x1CFFFFFF);
    }

    private android.graphics.drawable.Drawable litCapsule(boolean primary) {
        return matteBox(primary, dp(8));
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private abstract class Source {
        final String id;
        final String label;
        final String kind;
        Source(String id, String label, String kind) {
            this.id = id; this.label = label; this.kind = kind;
        }
        abstract void fetch(List<Lead> out) throws Exception;
    }

    private static final class Lead {
        String id;
        String type;
        String source;
        String title;
        String company;
        String url;
        String meta;
        String description;
        String date;
        long postedAt;
        long firstSeenAt;
        String payText;
        int payAmount;
        int payMin;
        int payMax;
        int baseMid;
        int bonusEst;
        boolean bonusIsEst;
        int signOnEst;
        boolean signOnIsEst;
        int equityEst;
        boolean equityIsEst;
        int totalCompEst;
        int minYoe = -1;
        int maxYoe = -1;
        boolean fullDescFetched;
        String annualBonus;
        String signOnBonus;
        String equityInfo;
        String perksInfo;
        String techStack;
        String expLevel;
        String roleLevel; // "regular", "senior", "staff", "principal", "junior", "management"
        String roleTrack; // "core", "fullstack", "backend", "frontend", "ai", "excluded", "bounty"
        boolean isJustPosted;
        boolean usEligible;
        boolean usExplicit;
        boolean isRemote;
        String employmentType; // "full", "part", or ""
        boolean nonUsdCurrency;
        boolean seniorRole;
        boolean irrelevantRole;
        boolean junk;
        boolean isNew;
        String realTalk;
        String redFlags;
        String highlights;
        int tasteDelta;
        String reason;
        int score;
        int foreignState = -1;
        String scoreHay;
    }
}
