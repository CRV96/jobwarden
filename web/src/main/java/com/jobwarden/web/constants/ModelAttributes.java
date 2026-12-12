package com.jobwarden.web.constants;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * Names the templates read from the model. Thymeleaf reserves {@code application}, {@code session} and
 * {@code param}, so never use those.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ModelAttributes {
	/** The selected profile, or {@code null}; every page's sidebar shows it. */
	public static final String CURRENT_PROFILE = "currentProfile";
	/** Every profile, for switching to another one from the sidebar. */
	public static final String SIDEBAR_PROFILES = "sidebarProfiles";

	/** The ids of the profiles with a password, which the lists mark with a lock */
	public static final String PROFILES_WITH_PASSWORD = "profilesWithPassword";
	/** The version running and the latest release, an {@code UpdateStatus}: the sidebar and the settings show it. */
	public static final String UPDATE = "update";
	/** How many applications the selected profile has, next to Jobs in the sidebar. */
	public static final String APPLICATION_COUNT = "applicationCount";
	/** How many found jobs wait on the AI Assistant page, next to AI Assistant in the sidebar. */
	public static final String DISCOVER_COUNT = "discoverCount";
	/** How many recruiters' emails wait in the inbox, next to Inbox in the sidebar. */
	public static final String INBOX_COUNT = "inboxCount";
	/**
	 * The inbox page: the profile's mailbox (a {@code MailAccount}) or {@code null}, the emails waiting (a list of
	 * {@code EmailUpdate}), the jobs to pick for one (a list of {@code ApplicationSummary}), the statuses an email can
	 * give, the providers to pick the server from, the form as typed and why it failed.
	 */
	public static final String MAIL_ACCOUNT = "mailAccount";
	public static final String EMAIL_UPDATES = "emailUpdates";
	public static final String INBOX_JOBS = "inboxJobs";
	public static final String EMAIL_STATUSES = "emailStatuses";
	public static final String MAIL_PROVIDERS = "mailProviders";
	/** The provider the mailbox form starts on. */
	public static final String MAIL_PROVIDER = "mailProvider";

	/** Where a mail server on this computer answers, such as Proton Mail Bridge: 127.0.0.1, or from a container its name for the computer */
	public static final String LOCAL_MAIL_HOST = "localMailHost";
	public static final String MAIL_FORM = "mailForm";
	public static final String MAIL_ERROR = "mailError";
	/** While the mailbox is read in the background: since when, for the card to ask until it's read after that. */
	public static final String MAIL_READ_SINCE = "mailReadSince";
	/** A message the page shows in its corner for a few seconds, e.g. that the mailbox is connected. */
	public static final String TOAST = "toast";
	/** How often the mailbox is read, as Settings offers it; and the choices there. */
	public static final String READING_INTERVAL = "readingInterval";
	public static final String READING_INTERVALS = "readingIntervals";
	public static final String INBOX_AUTOMATIONS = "inboxAutomations";
	public static final String INBOX_SAVED = "inboxSaved";
	/** The profile's photo: saved or removed, said once back on the settings page, or why it wasn't saved */
	public static final String PROFILE_IMAGE_SAVED = "profileImageSaved";
	public static final String PROFILE_IMAGE_REMOVED = "profileImageRemoved";
	public static final String PROFILE_IMAGE_ERROR = "profileImageError";
	/** The profile's new name, said once back on the settings page; or why not, with the name typed. */
	public static final String PROFILE_NAME_SAVED = "profileNameSaved";
	public static final String PROFILE_NAME_ERROR = "profileNameError";
	public static final String PROFILE_NAME_TYPED = "profileNameTyped";
	/** A profile deleted (its name, said once on the Profiles page), or not, as its name wasn't typed to confirm. */
	public static final String PROFILE_DELETED = "profileDeleted";
	/** The profile logged out of in this browser, said once on the Profiles page. */
	public static final String PROFILE_LOGGED_OUT = "profileLoggedOut";
	public static final String PROFILE_DELETE_ERROR = "profileDeleteError";
	/** The largest photo file, in bytes, which the page checks before sending one. */
	public static final String PROFILE_IMAGE_MAX_BYTES = "profileImageMaxBytes";
	/** Whether the profile has a password; it set, changed or removed one, said once on the settings page; or why not. */
	public static final String PROFILE_HAS_PASSWORD = "profileHasPassword";
	public static final String PROFILE_PASSWORD_MIN_LENGTH = "profilePasswordMinLength";
	public static final String PROFILE_PASSWORD_SAVED = "profilePasswordSaved";
	public static final String PROFILE_PASSWORD_REMOVED = "profilePasswordRemoved";
	public static final String PROFILE_PASSWORD_ERROR = "profilePasswordError";
	/** Why the password wasn't removed: the form to remove it comes back open, saying so */
	public static final String PROFILE_PASSWORD_REMOVE_ERROR = "profilePasswordRemoveError";
	/** The profile chosen, which asks for its password first; why the one typed didn't open it. */
	public static final String UNLOCKING_PROFILE = "unlockingProfile";
	public static final String UNLOCK_ERROR = "unlockError";
	/** Claude's latest sorting of the updates waiting, and its prompt; what JobWarden and Claude decided lately. */
	public static final String SORT_REQUEST = "sortRequest";
	public static final String SORT_PROMPT = "sortPrompt";
	public static final String DECIDED_FOR_YOU = "decidedForYou";
	/** The statistics page: how the applications went, the verdict on the fit scores, and the tailored CVs' gaps. */
	public static final String STATISTICS = "statistics";
	public static final String CALIBRATION = "calibration";
	public static final String MISSING_KEYWORDS = "missingKeywords";
	/** Whether Claude finished sorting since the card last asked: the card then loads the updates anew. */
	public static final String SORT_FINISHED = "sortFinished";
	/** The languages the settings page offers. */
	public static final String LANGUAGES = "languages";
	/** The selected language, as a {@code Language}. */
	public static final String CURRENT_LANGUAGE = "currentLanguage";
	/** The address of the app, for the browser extension's settings. */
	public static final String SERVER_URL = "serverUrl";
	/** What the list shows: its search, status filter, order and page, as an {@code ApplicationListParams}. */
	public static final String LIST_PARAMS = "listParams";
	/** The list's rows, a {@code Page} of them. */
	public static final String APPLICATION_PAGE = "applicationPage";
	/** How many jobs archiving those unchanged since a day archived: said once, in the settings. */
	public static final String ARCHIVED_BY_DATE = "archivedByDate";
	/** How many applications the profile archived, for the list's Archived filter. */
	public static final String ARCHIVED_COUNT = "archivedCount";
	/** How many of the applications the search finds have each status, for the status filter. */
	public static final String STATUS_COUNTS = "statusCounts";
	/** The sites the profile has an icon for (a set of sources): the pages show it instead of a generic one. */
	public static final String ICON_SOURCES = "iconSources";
	/**
	 * The profile's applications with a company logo, each with its version (a map of ids to when it last changed): the
	 * pages show it before the job's title, at an address with the version.
	 */
	public static final String LOGO_APPLICATIONS = "logoApplications";
	/**
	 * The calendar page's view (a {@code CalendarView}), the views it offers, and the day it shows the month,
	 * week or day of (a {@code LocalDate}).
	 */
	public static final String CALENDAR_VIEW = "calendarView";
	public static final String CALENDAR_VIEWS = "calendarViews";
	public static final String CALENDAR_DATE = "calendarDate";
	/** Every type the calendar's legend can show, and the ones it shows, a set of {@code CalendarEntryType}. */
	public static final String CALENDAR_TYPES = "calendarTypes";
	public static final String CALENDAR_SHOWN_TYPES = "calendarShownTypes";
	/** The address calendar apps subscribe to the profile's calendar at, and the same as webcal:. */
	public static final String CALENDAR_FEED_URL = "calendarFeedUrl";
	public static final String CALENDAR_WEBCAL_URL = "calendarWebcalUrl";
	/** What the feed whose address the Subscribe menu gives has, a set of {@code CalendarEntryType}. */
	public static final String CALENDAR_FEED_TYPES = "calendarFeedTypes";
	/** The month view's grid, a {@code CalendarMonth}; the week and day views' days, a {@code CalendarDays}. */
	public static final String CALENDAR_MONTH = "calendarMonth";
	public static final String CALENDAR_DAYS = "calendarDays";
	/** What's coming up, next to the calendar: a list of {@code CalendarEntry}. */
	public static final String UPCOMING = "upcoming";
	/**
	 * A job's interview brief card: the job's id, its brief (an {@code InterviewBrief}) or {@code null}, the latest
	 * request for one or {@code null}, and while that waits, what to paste into Claude Code.
	 */
	public static final String PREP_JOB_ID = "prepJobId";
	/**
	 * A job's fit card: the job's id, its fit (a {@code JobFit}) or {@code null}, what JobWarden noticed (a list of
	 * {@code FitFlag}), the latest request to score it or {@code null}, and while that waits, what to paste into
	 * Claude Code. The list and the pipeline have the scores of the jobs they show, by job.
	 */
	public static final String FIT_JOB_ID = "fitJobId";
	public static final String JOB_FIT = "jobFit";
	public static final String FIT_FLAGS = "fitFlags";
	public static final String FIT_REQUEST = "fitRequest";
	public static final String FIT_PROMPT = "fitPrompt";
	public static final String FIT_SCORES = "fitScores";
	public static final String INTERVIEW_BRIEF = "interviewBrief";
	public static final String PREP_REQUEST = "prepRequest";
	public static final String PREP_PROMPT = "prepPrompt";
	/**
	 * A job's company research card: the job's id, what the AI Assistant found (a {@code CompanyResearch}) or
	 * {@code null}, the latest request for it or {@code null}, and while that waits, what to paste into Claude Code.
	 */
	public static final String RESEARCH_JOB_ID = "researchJobId";
	/**
	 * While the AI Assistant looks for a job's logo: the job's id, the latest request for it or {@code null}, what to
	 * paste into Claude Code, and the request the finder followed, or {@code null}.
	 */
	public static final String LOGO_JOB_ID = "logoJobId";
	/**
	 * In a container: that it is one, whether Claude Code is in it for Run, and the commands that install it there and
	 * sign it in, which Settings shows.
	 */
	public static final String IN_CONTAINER = "inContainer";
	public static final String CLAUDE_RUNS_HERE = "claudeRunsHere";
	public static final String DOCKER_INSTALL = "dockerInstall";
	public static final String DOCKER_SIGN_IN = "dockerSignIn";
	public static final String LOGO_REQUEST = "logoRequest";
	public static final String LOGO_PROMPT = "logoPrompt";
	public static final String LOGO_ASKED = "logoAsked";
	public static final String COMPANY_RESEARCH = "companyResearch";
	public static final String RESEARCH_REQUEST = "researchRequest";
	public static final String RESEARCH_PROMPT = "researchPrompt";
	/** A job's entries from today on, each with its reminders (a list of {@code CalendarEntry}), and the job. */
	public static final String REMINDER_ENTRIES = "reminderEntries";
	public static final String REMINDER_JOB_ID = "reminderJobId";
	/** The profile's CV, a {@code Cv}, and the fields the CV page shows, a {@code CvDetails}. */
	public static final String CV = "cv";
	public static final String CV_DETAILS = "cvDetails";
	/** The uploaded CV file, as the CV page shows it. */
	public static final String CV_FILE_PREVIEW = "cvFilePreview";
	/** The CV page's GitHub card: the account, its repositories, why GitHub couldn't be asked, Claude writing the projects. */
	public static final String GITHUB_ACCOUNT = "githubAccount";
	public static final String GITHUB_REPOSITORIES = "githubRepositories";
	public static final String GITHUB_ERROR = "githubError";
	public static final String GITHUB_USERNAME = "githubUsername";
	public static final String PROJECTS_REQUEST = "projectsRequest";
	public static final String PROJECTS_PROMPT = "projectsPrompt";
	public static final String MAX_REPOSITORIES = "maxRepositories";
	/** Why the uploaded CV file wasn't kept, or {@code null}. */
	public static final String UPLOAD_ERROR = "uploadError";
	/** The largest CV file, in bytes, which the page checks before sending one. */
	public static final String CV_MAX_BYTES = "cvMaxBytes";
	/** What importing a CSV file of jobs did, a {@code CsvImport}, or why it couldn't: shown once, in the settings. */
	public static final String CSV_IMPORT = "csvImport";
	public static final String CSV_IMPORT_ERROR = "csvImportError";
	/** The key in use for Adzuna's API, an {@code AdzunaKey}: in the settings. */
	public static final String ADZUNA_KEY = "adzunaKey";
	/**
	 * After saving an Adzuna key, shown once: what Adzuna said (an {@code AdzunaKeyCheck}), or why the form was
	 * refused; and the app ID again, after either, but never the app key. After removing the saved key, that it was.
	 */
	public static final String ADZUNA_CHECK = "adzunaCheck";
	public static final String ADZUNA_ERROR = "adzunaError";
	public static final String ADZUNA_APP_ID = "adzunaAppId";
	public static final String ADZUNA_REMOVED = "adzunaRemoved";
	/**
	 * How the server connects to its database, a {@code DatabaseLogin}, or {@code null} when its password can't be
	 * changed here; and the fewest characters a new password may have: in the settings.
	 */
	public static final String DATABASE_LOGIN = "databaseLogin";
	public static final String DATABASE_PASSWORD_MIN_LENGTH = "databasePasswordMinLength";
	/** After changing the database's password, shown once: that it was, or why it wasn't. */
	public static final String DATABASE_PASSWORD_SAVED = "databasePasswordSaved";
	public static final String DATABASE_PASSWORD_ERROR = "databasePasswordError";
	/** Today's date, for the pages that mark it. */
	public static final String TODAY = "today";
	/**
	 * The homepage: what the profile did lately (a {@code JobActivity}), its jobs by status (an
	 * {@code ApplicationStatus} → how many, in order) and the most in one, the next days' interviews, deadlines and
	 * follow-ups ({@code CalendarEntry}), how many requests are open for the assistant, and how many jobs are at Offer.
	 */
	public static final String ACTIVITY = "activity";
	public static final String JOBS_BY_STATUS = "jobsByStatus";
	public static final String MOST_IN_A_STATUS = "mostInAStatus";
	public static final String COMING_UP = "comingUp";
	public static final String OPEN_REQUESTS = "openRequests";
	public static final String OPEN_APPLY_REQUESTS = "openApplyRequests";
	public static final String OFFER_COUNT = "offerCount";
	/** The setup guide's steps, and how many of them are done. */
	public static final String SETUP_STEPS = "setupSteps";
	public static final String SETUP_DONE = "setupDone";
	/**
	 * Whether the profile has done every step of the setup guide: then the profile menu no longer offers it, nor does
	 * the page open it.
	 */
	public static final String SETUP_COMPLETE = "setupComplete";
	/** Whether the CV page has a name and an email: a job's tailored CV asks for them first when it hasn't. */
	public static final String HAS_CONTACTS = "hasContacts";
	/** Why some of the email updates chosen weren't applied: the inbox's list says so above them. */
	public static final String UPDATES_ERROR = "updatesError";
	/** The sidebar's link to the Jobs page, in the view it was left in: the list or the board. */
	public static final String JOBS_URL = "jobsUrl";
	/** The releases GitHub lists, the newest first, {@code Release}s: the What's new page shows them. */
	public static final String RELEASES = "releases";
	/** The releases new since the version a profile saw last, {@code Release}s: the popup after an update shows them. */
	public static final String WHATS_NEW = "whatsNew";
	/** The version a profile saw before the update, or {@code null}: the popup says what changed since. */
	public static final String WHATS_NEW_SINCE = "whatsNewSince";
	/**
	 * The release running, a {@code Release}, when GitHub lists it and a profile is selected: the page asks for the
	 * popup when the profile hasn't seen this version yet (whats-new.js).
	 */
	public static final String RUNNING_RELEASE = "runningRelease";
	/** Whether the profile was made after the release running came out: then it has no update to be told of. */
	public static final String PROFILE_AFTER_RELEASE = "profileAfterRelease";
	/**
	 * The board's columns: each status with the first page of its applications (a {@code Page}), in the order of the
	 * statuses. A column's next cards are a page too, of the status, for the search, or {@code null}.
	 */
	public static final String PIPELINE_COLUMNS = "pipelineColumns";
	public static final String PIPELINE_CARDS = "pipelineCards";
	public static final String PIPELINE_STATUS = "pipelineStatus";
	public static final String PIPELINE_SEARCH = "pipelineSearch";
	public static final String APPLICATIONS = "applications";
	public static final String JOB_APPLICATION = "jobApplication";
	public static final String STATUSES = "statuses";
	public static final String SELECTED_STATUS = "selectedStatus";
	public static final String REJECTION_REASONS = "rejectionReasons";
	public static final String INTERVIEW_FORMATS = "interviewFormats";
	/** The current date and time, to the minute: the default of the forms' date and time fields. */
	public static final String NOW = "now";
	/** Where an application's parts render: its own page, or the side panel. */
	public static final String VIEW = "view";
	/** What was typed into a form that's shown again with errors. */
	public static final String FORM = "form";
	/** Each form field's error message, by field name. */
	public static final String FIELD_ERRORS = "fieldErrors";
	public static final String EVENT_ERROR = "eventError";
	/** What the job's salary reads as, a {@code SalaryRange}, or {@code null}: the salary form starts with it. */
	public static final String SALARY_RANGE = "salaryRange";
	/** The currencies a salary can be typed in, ISO 4217 codes. */
	public static final String SALARY_CURRENCIES = "salaryCurrencies";
	/** What a salary can pay for, and whether it's before tax or after: the salary form's choices. */
	public static final String PAY_PERIODS = "payPeriods";
	public static final String PAY_BASES = "payBases";
	/** Why the location and salary weren't saved, and what was typed, a {@code JobDetailsForm}. */
	public static final String DETAILS_ERROR = "detailsError";
	public static final String DETAILS_FORM = "detailsForm";

	/** Why the description wasn't saved, and what was sent, for the editor to come back open with */
	public static final String DESCRIPTION_ERROR = "descriptionError";

	public static final String DESCRIPTION_FORM = "descriptionForm";
	public static final String PROFILES = "profiles";
	public static final String NAME = "name";
	public static final String NAME_ERROR = "nameError";
	/** What the profile's jobs pay, a {@code SalaryOverview}. */
	public static final String SALARY_OVERVIEW = "overview";
	/** The periods the salaries page can show salaries per. */
	public static final String SALARY_PERIODS = "salaryPeriods";
	/** The axes of the salaries page's charts, each a {@code ChartScale}: the ranges, and the medians by status. */
	public static final String RANGE_SCALE = "rangeScale";
	public static final String STATUS_SCALE = "statusScale";
	/** What the market pays across countries, a {@code MarketSalaries}, and its chart's axis, a {@code ChartScale}. */
	public static final String MARKET = "market";
	public static final String MARKET_SCALE = "marketScale";
	/** The market section's choices, a {@code MarketForm}, and the address that loads the section with them. */
	public static final String MARKET_FORM = "marketForm";
	public static final String MARKET_URL = "marketUrl";
	/** The roles and skills the market section offers, lists of text. */
	public static final String MARKET_ROLES = "marketRoles";
	public static final String MARKET_SKILLS = "marketSkills";
	/**
	 * The offers page: the offers side by side (an {@code OfferComparison}), what the market pays beside each (job id
	 * → {@code OfferMarket}), and the address that loads that row.
	 */
	public static final String OFFER_COMPARISON = "offerComparison";
	public static final String OFFER_MARKETS = "offerMarkets";
	public static final String OFFER_MARKET_URL = "offerMarketUrl";
	/**
	 * A job's offer: its id, its terms (a {@code JobOffer}), and its negotiation brief card: the brief (a
	 * {@code NegotiationBrief}) or {@code null}, the latest request for one or {@code null}, and while that waits,
	 * what to paste into the assistant.
	 */
	public static final String OFFER_JOB_ID = "offerJobId";
	public static final String JOB_OFFER = "jobOffer";
	/**
	 * What an offer pays all in (an {@code OfferTotal}, or {@code null}), and the choices of its extras' rows: their
	 * kinds ({@code OfferExtraKind}) and how often they're paid ({@code PayFrequency}).
	 */
	public static final String OFFER_TOTAL = "offerTotal";
	public static final String OFFER_EXTRA_KINDS = "offerExtraKinds";
	public static final String PAY_FREQUENCIES = "payFrequencies";
	public static final String NEGOTIATION_BRIEF = "negotiationBrief";
	public static final String NEGOTIATION_REQUEST = "negotiationRequest";
	public static final String NEGOTIATION_PROMPT = "negotiationPrompt";
	/**
	 * A job's cover letter card: the job's id, its {@code CoverLetter} or {@code null}, the latest request to write it
	 * or {@code null}, the prompt for Claude Code while it waits, whether it's being changed, and why a change wasn't
	 * saved. The letter as a page: the letter, the CV's details for its header, and the job.
	 */
	public static final String LETTER_JOB_ID = "letterJobId";
	public static final String COVER_LETTER = "coverLetter";
	public static final String LETTER_REQUEST = "letterRequest";
	public static final String LETTER_PROMPT = "letterPrompt";
	public static final String LETTER_EDITING = "letterEditing";
	public static final String LETTER_ERROR = "letterError";
	public static final String LETTER_DRAFT = "letterDraft";
	/** The day a cover letter is dated, written out in the profile's language. */
	public static final String LETTER_DATE = "letterDate";
	/**
	 * A job's outreach card: the job's id, its messages (a list of {@code OutreachDraft}), the latest request to
	 * write them or {@code null} and its prompt; one message, and why it wasn't saved.
	 */
	public static final String OUTREACH_JOB_ID = "outreachJobId";
	public static final String OUTREACH_DRAFTS = "outreachDrafts";
	public static final String OUTREACH_REQUEST = "outreachRequest";
	public static final String OUTREACH_PROMPT = "outreachPrompt";
	public static final String OUTREACH_DRAFT = "draft";
	public static final String OUTREACH_ERROR = "outreachError";
	/** How many messages the card showed as it asked Claude: ones that could be being changed when Claude is done. */
	public static final String OUTREACH_SHOWN = "outreachShown";
	/** Whether the job's letter being written starts from the profile's base letter, filled in for the job. */
	public static final String LETTER_FROM_BASE = "letterFromBase";
	/**
	 * The Cover letters page: its jobs (each a {@code LetterRow}), the one a fragment shows, which of them it lists
	 * (a {@code LetterFilter}), each filter's count, the job picked and its details, and the jobs a request was just
	 * made or cancelled for.
	 */
	public static final String LETTER_ROWS = "letterRows";
	public static final String LETTER_ROW = "row";
	public static final String LETTER_FILTER = "letterFilter";
	public static final String LETTER_FILTERS = "letterFilters";
	public static final String LETTER_COUNTS = "letterCounts";
	public static final String LETTER_TOTAL = "letterTotal";
	public static final String LETTERS_SELECTED = "lettersSelected";
	public static final String LETTERS_JOB = "lettersJob";
	public static final String LETTERS_ASKED = "lettersAsked";
	/**
	 * The letters Claude has to write, or is writing; those waiting, and what to paste into Claude Code for them, or
	 * {@code null}.
	 */
	public static final String LETTERS_OPEN = "lettersOpen";
	public static final String LETTERS_WAITING = "lettersWaiting";
	public static final String LETTERS_PROMPT = "lettersPrompt";
	/** The most letters asked of Claude at once: one session writes them all. */
	public static final String LETTERS_MAX_ASKED = "lettersMaxAsked";
	/** The profile's base letter or {@code null}, whether it's being changed, why a change wasn't kept, and what was typed. */
	public static final String BASE_LETTER = "baseLetter";
	public static final String BASE_LETTER_EDITING = "baseLetterEditing";
	public static final String BASE_LETTER_ERROR = "baseLetterError";
	public static final String BASE_LETTER_DRAFT = "baseLetterDraft";
	/**
	 * The CV page's story bank: the stories (a list of {@code Story}), the one being written or changed (a
	 * {@code Story}) or {@code null}, why it wasn't saved, and Claude drafting stories: its latest request and prompt.
	 */
	public static final String STORIES = "stories";
	public static final String STORY_FORM = "storyForm";
	public static final String STORY_ERROR = "storyError";
	public static final String STORY_REQUEST = "storyRequest";
	public static final String STORY_PROMPT = "storyPrompt";
	public static final String MAX_STORIES = "maxStories";
	/** An interview brief's stories from the story bank, a list of {@code Story}. */
	public static final String BRIEF_STORIES = "briefStories";
	/** The found job to review now, a {@code FoundJob}, or {@code null} when none waits. */
	public static final String FOUND_JOB = "foundJob";
	/** How many found jobs wait for a decision, for the search shown, and for all of them. */
	public static final String TO_REVIEW = "toReview";
	public static final String TO_REVIEW_ALL = "toReviewAll";
	/** The profile's saved searches, each a {@code SavedSearch}. */
	public static final String SAVED_SEARCHES = "savedSearches";
	/** The search page's address for each saved search (search id → address), to run or change it there. */
	public static final String SEARCH_URLS = "searchUrls";
	/** How many found jobs wait for each saved search (search id → count), and for none (key 0). */
	public static final String SEARCH_COUNTS = "searchCounts";
	/** The saved search the AI Assistant page shows the jobs of, or {@code null} for all of them. */
	public static final String SELECTED_SEARCH = "selectedSearch";
	/** The latest requests to Claude, each an {@code AiRequest}; and whether one is still open. */
	public static final String AI_REQUESTS = "aiRequests";
	public static final String AI_OPEN = "aiOpen";
	/** Why a request to Claude wasn't made, or {@code null}. */
	public static final String AI_ERROR = "aiError";
	/** The jobs found for the latest requests (request id → list of {@code FoundJob}). */
	public static final String AI_REQUEST_JOBS = "aiRequestJobs";
	/** The prompt that hands each waiting request to Claude Code (request id → {@code ClaudePrompts.Prompt}). */
	public static final String AI_PROMPTS = "aiPrompts";
	/** The prompt that has Claude Code pick up every request on its own, now and then. */
	public static final String AI_LOOP_PROMPT = "aiLoopPrompt";
	/** Whether the profile has a CV, uploaded or filled in, for the preset that matches jobs against it. */
	public static final String HAS_CV = "hasCv";
	/** The companies the profile watches, and those its jobs suggest. */
	public static final String WATCHED_COMPANIES = "watchedCompanies";
	public static final String WATCHLIST_SUGGESTIONS = "watchlistSuggestions";
	/** Whether the profile has saved searches, which the watchlist's postings are matched against. */
	public static final String WATCHLIST_HAS_SEARCHES = "watchlistHasSearches";
	/** What adding or checking did, why each link that couldn't be watched couldn't, and those links, to correct. */
	public static final String WATCHLIST_MESSAGES = "watchlistMessages";
	public static final String WATCHLIST_ERRORS = "watchlistErrors";
	public static final String WATCHLIST_LINKS = "watchlistLinks";
	/**
	 * A job's AI-proof CV: the job's id, its {@code TailoredCv} or {@code null}, the latest request to tailor it or
	 * {@code null}, and the prompt that hands that request to Claude Code while it waits.
	 */
	public static final String CV_JOB_ID = "cvJobId";
	public static final String TAILORED_CV = "tailoredCv";
	public static final String CV_REQUEST = "cvRequest";
	public static final String CV_PROMPT = "cvPrompt";
	/**
	 * The Who's hiring page: what it shows ({@code HiringParams}), its posts and recruiters, the hashtags and
	 * countries of all the posts to filter by, the latest request to Claude for posts with its prompt, and why a
	 * recruiter wasn't added. One post, or one recruiter, for the parts HTMX swaps.
	 */
	public static final String HIRING_PARAMS = "hiringParams";
	public static final String HIRING_POSTS = "hiringPosts";
	public static final String RECRUITERS = "recruiters";
	public static final String HIRING_TAGS = "hiringTags";
	public static final String HIRING_COUNTRIES = "hiringCountries";
	public static final String HIRING_REQUEST = "hiringRequest";
	public static final String HIRING_PROMPT = "hiringPrompt";
	public static final String HIRING_ERROR = "hiringError";
	public static final String POST = "post";
	public static final String RECRUITER = "recruiter";
	/** The tabs and the "posted within" choices the Who's hiring page offers. */
	public static final String HIRING_TABS = "hiringTabs";
	public static final String POSTED_PERIODS = "postedPeriods";
	/**
	 * The Recruiters tab: the recruiters its filter and its search show, how many each filter has (a map), and
	 * the filters.
	 */
	public static final String RECRUITERS_SHOWN = "recruitersShown";
	public static final String RECRUITER_COUNTS = "recruiterCounts";
	public static final String RECRUITER_FILTERS = "recruiterFilters";
	/** What the page asks Claude for, an {@code AiRequestKind}, and how many recruiters it can ask for. */
	public static final String ASK_KIND = "askKind";
	public static final String RECRUITER_COUNTS_OFFERED = "recruiterCountsOffered";
	/** Whether the follow button answers HTMX, to take the place of each of the recruiter's (hx-swap-oob). */
	public static final String FOLLOW_OOB = "followOob";
	/**
	 * The Auto-apply page: the answers its form shows (an {@code ApplicationAnswers}, or the form typed when it
	 * didn't save), the Saved jobs Claude can apply to, the jobs queued with how each went, and the latest run of
	 * Claude with its prompt. The CV's contact details show with the answers.
	 */
	public static final String APPLY_ANSWERS = "applyAnswers";
	public static final String APPLY_JOBS = "applyJobs";
	public static final String APPLY_ITEMS = "applyItems";
	public static final String APPLY_RUN = "applyRun";
	public static final String APPLY_PROMPT = "applyPrompt";
	public static final String APPLY_ERROR = "applyError";
	/** The cover letter choices of the Auto-apply page's answers. */
	public static final String COVER_LETTERS = "coverLetters";
	/** The CV page's list of CVs tailored to jobs, each a {@code TailoredCv}, and their jobs (id → summary). */
	public static final String TAILORED_CVS = "tailoredCvs";
	public static final String TAILORED_JOBS = "tailoredJobs";
	/** The latest decisions on the AI Assistant page, each a {@code FoundJob}. */
	public static final String RECENT_DECISIONS = "recentDecisions";
	/** A search just saved, a {@code SavedSearch}. */
	public static final String SAVED_SEARCH = "savedSearch";
	/** The address the AI assistant connects to: the app's MCP endpoint. */
	public static final String MCP_URL = "mcpUrl";
	/** The AI assistants a profile can work with, each an {@code Assistant}, and whether its choice was just saved. */
	public static final String ASSISTANTS = "assistants";
	public static final String ASSISTANT_SAVED = "assistantSaved";
	/** How to connect each assistant to the MCP server (an {@code Assistant} → a command, or what to add to its configuration). */
	public static final String ASSISTANT_CONNECTION = "assistantConnection";
	/** Whether each assistant has JobWarden's MCP server on this computer (an {@code Assistant} → a {@code Connection}). */
	public static final String ASSISTANT_STATES = "assistantStates";
	/** About JobWarden: its repository on GitHub (e.g. CRV96/jobwarden), and who made it, with their GitHub profile. */
	public static final String REPOSITORY = "repository";
	public static final String AUTHOR = "author";
	public static final String AUTHOR_URL = "authorUrl";
	/**
	 * What Run did: the assistant's name, and whether it started, or else why not ({@code RunRefusedException.Reason}).
	 */
	public static final String RUN_ASSISTANT = "runAssistant";
	/** How one signs the assistant in on this computer, e.g. claude auth login: when Run finds it signed out. */
	public static final String RUN_SIGN_IN = "runSignIn";
	/**
	 * A job's AI Assistant overview: the job, its cards ({@code AssistantCard}), and whether the assistant is on
	 * one, so the overview asks again; with the job's fit as {@code jobFit}.
	 */
	public static final String OVERVIEW_JOB_ID = "overviewJobId";
	public static final String OVERVIEW_CARDS = "overviewCards";
	public static final String OVERVIEW_WORKING = "overviewWorking";
	public static final String RUN_STARTED = "runStarted";
	public static final String RUN_REFUSED = "runRefused";
	/** What the search page searches for, a {@code SearchCriteria}. */
	public static final String SEARCH_CRITERIA = "criteria";
	/** The search page's queries, a {@code GeneratedQueries}, and the platform whose query it shows. */
	public static final String QUERIES = "queries";
	public static final String SELECTED_PLATFORM = "selectedPlatform";
	public static final String PLATFORMS = "platforms";
	/** Each platform's icon, by the platform's name. */
	public static final String PLATFORM_ICONS = "platformIcons";
	public static final String GOOGLE_WORD_LIMIT = "googleWordLimit";
	/** The description the search page's filters were filled in from, if they were. */
	public static final String DESCRIPTION = "description";
	/** The descriptions the search page offers as examples. */
	public static final String EXAMPLES = "examples";
	public static final String WORK_TYPES = "workTypes";
	public static final String EMPLOYMENT_TYPES = "employmentTypes";
	public static final String RECENCIES = "recencies";
	/** What each field of chips on the search page suggests, lists of {@code TagSuggestion}. */
	public static final String TITLE_SUGGESTIONS = "titleSuggestions";
	public static final String LOCATION_SUGGESTIONS = "locationSuggestions";
	public static final String SKILL_SUGGESTIONS = "skillSuggestions";
	public static final String SITE_SUGGESTIONS = "siteSuggestions";
	/** The job boards the search page offers to add with one click. */
	public static final String JOB_BOARDS = "jobBoards";
	/** The Interview prep page's preps, {@code PrepSummary}s; the jobs a new one can be for; the new one's form. */
	public static final String PREPS = "preps";
	public static final String PREP_JOBS = "prepJobs";
	/** Every job of the profile's, by id, for the preps' jobs. */
	public static final String PREP_JOBS_BY_ID = "prepJobsById";
	public static final String PREP_FORM = "prepForm";
	public static final String PREP_KINDS = "prepKinds";
	/** One prep, a {@code Prep}; the job it's for, if the profile has it; why the last change wasn't kept. */
	public static final String PREP = "prep";
	public static final String PREP_JOB = "prepJob";
	public static final String PREP_ERROR = "prepError";
	/** The question picked, a {@code PrepQuestion}, and the version of its answer shown, a {@code PrepAnswer}. */
	public static final String PREP_QUESTION = "question";
	public static final String PREP_VERSION = "version";
	/** What the profile asked the AI Assistant about the question picked, waiting, {@code PrepAsk}s. */
	public static final String PREP_QUESTION_ASKS = "questionAsks";
	/** The story bank's titles, by id, for the stories an answer tells. */
	public static final String PREP_STORIES = "prepStories";
	/** The categories a question can be in, in order; the prep's questions by category, in that order. */
	public static final String PREP_CATEGORIES = "categories";
	public static final String PREP_GROUPS = "questionGroups";
	/** How far along a question can be, in order. */
	public static final String PREP_STATUSES = "statuses";
	/** The prep's latest request to the AI Assistant, and the prompt to start it while it waits. */
	public static final String PREP_ASSISTANT_REQUEST = "assistantRequest";
	public static final String PREP_ASSISTANT_PROMPT = "assistantPrompt";
	/** The request the assistant bar last saw open, which it shows the end of, with what it wrote. */
	public static final String PREP_FINISHED = "prepFinished";
	/** The apps to talk the question picked through with the profile's assistant, an {@code AssistantPrompts.Prompt}. */
	public static final String PREP_DISCUSS = "prepDiscuss";
	/** An answer's version just saved, a {@code PrepAnswer}. */
	public static final String PREP_SAVED = "saved";
	/** Where the question picked is in the list, from 1; the questions before and after it, {@code PrepQuestion}s. */
	public static final String PREP_POSITION = "prepPosition";
	public static final String PREP_PREVIOUS = "prepPrevious";
	public static final String PREP_NEXT = "prepNext";
	/** The prep's tab shown, a {@code PrepTab}; every tab, in order. */
	public static final String PREP_TAB = "prepTab";
	public static final String PREP_TABS = "prepTabs";
	/** The prep's study topics, {@code StudyTopic}s, the most needed first; and by id, for what's asked about them. */
	public static final String PREP_TOPICS = "topics";
	public static final String PREP_TOPICS_BY_ID = "topicsById";
	/** The prep's quizzes, {@code Quiz}zes, the latest first; and by id, for what's asked about them. */
	public static final String PREP_QUIZZES = "quizzes";
	public static final String PREP_QUIZZES_BY_ID = "quizzesById";
	/** What waits for the AI Assistant, by what it's about: {@code PrepAskGroup}s. */
	public static final String PREP_ASK_GROUPS = "askGroups";
	/** What a technical prep's topic field suggests, {@code TagSuggestion}s: the CV's skills, then technologies. */
	public static final String PREP_TOPIC_SUGGESTIONS = "topicSuggestions";
	/** How far along a topic can be, and how much it can matter, in order. */
	public static final String PREP_TOPIC_STATUSES = "topicStatuses";
	/** The courses of the prep's topics, each once: {@code PrepCourse}s. */
	public static final String PREP_COURSES = "courses";
	/** For each topic, by id: the best score of its quizzes, out of 100, and the apps to learn it in a conversation. */
	public static final String PREP_TOPIC_SCORES = "topicScores";
	public static final String PREP_LEARN = "prepLearn";
	/** What waits for the AI Assistant on each topic, and the quizzes on it, by the topic's id: lists, maybe empty. */
	public static final String PREP_TOPIC_ASKS = "topicAsks";
	public static final String PREP_TOPIC_QUIZZES = "topicQuizzes";
	/**
	 * What to learn, to pick in the Study tab's field of topics: {@code TagSuggestion}s; and the topics typed in it that
	 * weren't added, shown in it again.
	 */
	public static final String PREP_STUDY_SUGGESTIONS = "studySuggestions";
	public static final String PREP_TYPED_TOPICS = "typedTopics";
	/** The quiz taken, a {@code Quiz}; the attempt at it, a {@code QuizAttempt}; and its question shown, from 0. */
	public static final String PREP_QUIZ = "quiz";
	public static final String PREP_ATTEMPT = "attempt";
	public static final String PREP_QUIZ_INDEX = "index";
	/** The quiz's study topic, a {@code StudyTopic}, when it's on one. */
	public static final String PREP_QUIZ_TOPIC = "quizTopic";
	/** Whether a quiz on the mistakes of the quiz shown waits for the AI Assistant. */
	public static final String PREP_MISTAKES_ASKED = "mistakesAsked";
	/** How much right, out of 100, passes a quiz. */
	public static final String PREP_PASS_PERCENT = "passPercent";
	/** Why the answer to a quiz's question wasn't kept: nothing was chosen. */
	public static final String PREP_QUIZ_HINT = "quizHint";
}
