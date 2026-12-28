// The pages work without this file. It only prevents two mistakes on forms:
// an action that cannot be undone asks for confirmation, and a double click sends once.
document.addEventListener("submit", (event) => {
	const form = event.target;
	const question = form.dataset.confirm;
	if (form.dataset.sent || (question && !window.confirm(question))) {
		event.preventDefault();
		return;
	}
	if (form.method === "post") {
		form.dataset.sent = "true";
	}
});

// The browser can restore a page as it was when the user goes back
window.addEventListener("pageshow", () => {
	document.querySelectorAll("form[data-sent]").forEach((form) => delete form.dataset.sent);
});
