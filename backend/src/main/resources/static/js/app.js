// The pages work without this file. It prevents three mistakes on forms (an action that cannot
// be undone asks for confirmation, a double click sends once, a file that is too large is
// refused before it is sent) and lets the user read a password.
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

document.querySelectorAll("input[data-max-size]").forEach((input) => {
	const max = Number(input.dataset.maxSize);
	input.addEventListener("change", () => {
		const tooLarge = [...input.files].some((file) => file.size > max);
		input.setCustomValidity(tooLarge ? `Ce fichier dépasse ${max / 1024 / 1024} Mo. Choisissez-en un plus petit, ou déposez un lien.` : "");
		input.reportValidity();
	});
});

document.querySelectorAll('input[type="password"]').forEach((input) => {
	const box = document.createElement("div");
	const toggle = document.createElement("button");
	const label = input.labels[0].textContent;
	const show = (visible) => {
		input.type = visible ? "text" : "password";
		toggle.textContent = visible ? "Masquer" : "Afficher";
		toggle.setAttribute("aria-label", `${toggle.textContent} : ${label}`);
	};
	box.className = "reveal";
	toggle.type = "button";
	toggle.addEventListener("click", () => show(input.type === "password"));
	// A password field again before sending, so that the browser does not keep the text
	input.form.addEventListener("submit", () => show(false));
	const focused = document.activeElement === input;
	input.replaceWith(box);
	box.append(input, toggle);
	show(false);
	if (focused) {
		input.focus();
	}
});
