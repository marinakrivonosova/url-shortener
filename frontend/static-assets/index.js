document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("long-url-form");
    const input = document.getElementById("url");
    const submitButton = document.getElementById("submit");
    const resultContainer = document.getElementById("result-container");
    const shortUrlParagraph = document.getElementById("short-url");

    // Every message is written with textContent, never innerHTML,
    // because error messages can contain the user's own input.
    function resetResult() {
        resultContainer.querySelector(".copy-button")?.remove();
        shortUrlParagraph.replaceChildren();
        resultContainer.style.display = "none";
    }

    function showError(text) {
        resetResult();
        const span = document.createElement("span");
        span.style.color = "darkred";
        span.textContent = text;
        shortUrlParagraph.append(span);
        resultContainer.style.display = "block";
    }

    function showShortUrl(shortUrl) {
        resetResult();

        const link = document.createElement("a");
        link.href = shortUrl;
        link.target = "_blank";
        link.rel = "noopener noreferrer";
        link.textContent = shortUrl;
        shortUrlParagraph.append("Shortened URL: ", link);

        const copyButton = document.createElement("button");
        copyButton.textContent = "Copy";
        copyButton.classList.add("copy-button");
        copyButton.addEventListener("click", () => {
            navigator.clipboard.writeText(shortUrl).then(
                () => {
                    copyButton.textContent = "Copied!";
                    setTimeout(() => { copyButton.textContent = "Copy"; }, 2000);
                },
                () => { copyButton.textContent = "Copy failed"; }
            );
        });
        resultContainer.append(copyButton);
        resultContainer.style.display = "block";
    }

    form.addEventListener("submit", async (event) => {
        event.preventDefault();
        const url = input.value.trim();

        if (!url) {
            showError("Please enter a valid URL.");
            return;
        }

        submitButton.disabled = true;
        try {
            // Relative path: nginx proxies /short-url to the application
            const response = await fetch("/short-url", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ url }),
            });
            const data = await response.json().catch(() => ({}));

            if (!response.ok) {
                showError(data.message || `Request failed (${response.status})`);
            } else {
                showShortUrl(data.shortUrl);
            }
        } catch (error) {
            showError("Could not reach the server. Please try again.");
        } finally {
            submitButton.disabled = false;
        }
    });
});
