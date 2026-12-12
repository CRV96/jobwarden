/*
 * The Interview prep page: the bar that stays at the top, and how long an answer takes to say, as it's typed.
 *
 * data-sticky-bar: a bar that stays at the top while the page scrolls (position: sticky). What's scrolled to, a link to
 * a #topic or HTMX's show:, stops below it, not under it: the page's scroll-padding-top follows the bar's height.
 *
 * data-quiz-keys: a quiz's question to answer. The keys 1 to 9 choose its options, as the page numbers them, unless
 * something is typed in a field; Enter then checks the answer, as the browser sends the form.
 *
 * How long an answer takes to say: it's said, not read, at about 130 words a minute, so two minutes is some 260 words.
 * data-speaking="<id>" on the answer's field: the element with that id shows its words and the time, from its
 * data-label, where {0} is the words and {1} the time, e.g. 1:45. With data-aim, the seconds to aim for in the
 * question's category, it says so too (data-aim-label, {0} the time), and is marked data-over once the answer takes
 * longer.
 */
const WORDS_PER_MINUTE = 130;

let barWatched = null;

const barSizes = new ResizeObserver(padBelowBar);

function padBelowBar() {
	const bar = document.querySelector('[data-sticky-bar]');
	document.documentElement.style.scrollPaddingTop = bar ? `${bar.offsetHeight}px` : '';
}

/**
 * Watches the bar's height; HTMX swaps a new bar in with the tab. On the page's first load, what the link points to is
 * scrolled to again, below the bar: the browser scrolled to it before the bar's height was known.
 */
function watchBar(firstLoad) {
	const bar = document.querySelector('[data-sticky-bar]');
	if (bar !== barWatched) {
		if (barWatched) {
			barSizes.unobserve(barWatched);
		}
		if (bar) {
			barSizes.observe(bar);
		}
		barWatched = bar;
	}
	padBelowBar();
	if (firstLoad && bar && location.hash.length > 1) {
		document.getElementById(decodeURIComponent(location.hash.slice(1)))?.scrollIntoView();
	}
}

function words(text) {
	const trimmed = text.trim();
	return trimmed === '' ? 0 : trimmed.split(/\s+/u).length;
}

function seconds(count) {
	return Math.round((count * 60) / WORDS_PER_MINUTE);
}

function time(total) {
	return `${Math.floor(total / 60)}:${String(total % 60).padStart(2, '0')}`;
}

function showSpeakingTime(field) {
	const shown = document.getElementById(field.dataset.speaking);
	if (!shown?.dataset.label) {
		return;
	}
	const count = words(field.value);
	const said = seconds(count);
	let text = shown.dataset.label.replace('{0}', String(count)).replace('{1}', time(said));
	const aim = Number(shown.dataset.aim);
	if (aim > 0 && shown.dataset.aimLabel) {
		text += ` · ${shown.dataset.aimLabel.replace('{0}', time(aim))}`;
	}
	shown.toggleAttribute('data-over', aim > 0 && said > aim);
	shown.textContent = text;
}

export function speakingTime(target) {
	if (!(target instanceof HTMLTextAreaElement && target.dataset.speaking)) {
		return false;
	}
	showSpeakingTime(target);
	return true;
}

// The answer shown when the page loads, and each time HTMX swaps another in; and the bar, with the tab
document.addEventListener('htmx:load', (event) => {
	const root = event.detail?.elt;
	watchBar(root === document.body);
	if (root instanceof Element) {
		const fields = root.matches('textarea[data-speaking]') ? [root] : root.querySelectorAll('textarea[data-speaking]');
		fields.forEach(showSpeakingTime);
	}
});

document.addEventListener('keydown', (event) => {
	const form = document.querySelector('form[data-quiz-keys]');
	if (!form || event.altKey || event.ctrlKey || event.metaKey || !/^[1-9]$/u.test(event.key)) {
		return;
	}
	const typing = event.target instanceof Element
		&& event.target.matches('textarea, select, [contenteditable], input:not([type="radio"], [type="checkbox"])');
	const option = form.querySelectorAll('input[name="option"]')[Number(event.key) - 1];
	if (!typing && option) {
		event.preventDefault();
		option.click();
		option.focus();
	}
});
