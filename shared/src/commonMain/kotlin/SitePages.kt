/** What the login and update screens do with the pages of the website, the same way on every platform. */

const val LOGIN_URL = "https://psnprofiles.com/login"
const val UPDATE_URL = "https://psnprofiles.com/?update"

/**
 * If the browser is at [url] with these [cookies], did the login succeed?
 * A cookie on /login itself proves nothing: it can be left over from an expired session, and Cloudflare shows its check
 * there. A successful login leads to another page.
 */
fun hasSignedIn(url: String, cookies: String): Boolean = !url.startsWith(LOGIN_URL) && "psnprofiles_session" in cookies

/** Very likely the website went back to the profile after the update. */
fun hasLeftUpdate(url: String): Boolean =
    "update" !in url && "recaptcha" !in url && url.length > 25 && !url.endsWith("/")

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

/** Makes the update form fit the screen and tells the app when the update is done. */
val UPDATE_SCRIPT = """
    (function() {
        var viewport = document.querySelector('meta[name=viewport]');
        if(!viewport) {
            viewport = document.createElement('meta');
            viewport.name = 'viewport';
            document.head.appendChild(viewport);
        }
        viewport.content = 'width=device-width, initial-scale=1.0';

        // The update happens via AJAX, observe the screen for the success growl notification
        setInterval(function() {
            if (document.body.innerText.indexOf('has been updated') !== -1 || document.body.innerText.indexOf('Updated') !== -1) {
                if (window.AndroidBridge) window.AndroidBridge.success();
                else if (window.webkit) window.webkit.messageHandlers.updated.postMessage('');
            }
        }, 500);

        // Auto-center the dropdown if it is present
        var dropdown = document.querySelector('.dropdown-menu');
        if (dropdown) {
            dropdown.style.display = 'block';
            dropdown.style.position = 'fixed';
            dropdown.style.top = '20%';
            dropdown.style.left = '50%';
            dropdown.style.transform = 'translate(-50%, 0)';
            dropdown.style.zIndex = '9999';
            dropdown.style.background = '#1a1a1a';
            dropdown.style.padding = '16px';
            dropdown.style.borderRadius = '8px';
        }

        var growls = document.getElementById('growls');
        if (growls) {
            growls.style.position = 'fixed';
            growls.style.top = '30%';
            growls.style.left = '50%';
            growls.style.transform = 'translate(-50%, 0)';
            growls.style.zIndex = '99999';
        }
    })();
""".trimIndent()
