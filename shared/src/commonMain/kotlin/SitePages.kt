/** What the login screen does with the pages of the website, the same way on every platform. */

const val LOGIN_URL = "https://psnprofiles.com/login"

/**
 * If the browser is at [url] with these [cookies], did the login succeed?
 * A cookie on /login itself proves nothing: it can be left over from an expired session, and Cloudflare shows its check
 * there. A successful login leads to another page.
 */
fun hasSignedIn(url: String, cookies: String): Boolean = !url.startsWith(LOGIN_URL) && "psnprofiles_session" in cookies

/** Presses "Continue as ..." after a short countdown. */
val CONTINUE_LOGIN_SCRIPT = """
    (function() {
        var buttons = document.querySelectorAll('button, a, input[type="submit"], input[type="button"], div.button');
        var targetBtn = null;
        for (var i = 0; i < buttons.length; i++) {
            var text = (buttons[i].innerText || buttons[i].value || '').trim();
            if (text.toLowerCase().includes('continue as ')) {
                targetBtn = buttons[i];
                break;
            }
        }

        if (targetBtn) {
            targetBtn.style.transition = "all 0.3s ease";
            targetBtn.style.backgroundColor = "#ff9800"; // Visual indicator
            var countdown = 3;
            function updateText() {
                if (countdown > 0) {
                    var newStr = "Auto Login in " + countdown + "...";
                    if (targetBtn.tagName.toLowerCase() === 'input') {
                        targetBtn.value = newStr;
                    } else {
                        targetBtn.innerText = newStr;
                    }
                    countdown--;
                    setTimeout(updateText, 1000);
                } else {
                    targetBtn.click();
                }
            }
            updateText();
        }
    })();
""".trimIndent()
