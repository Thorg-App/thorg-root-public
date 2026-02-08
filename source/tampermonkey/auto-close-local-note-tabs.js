// ==UserScript==
// @name         Auto-Close Notes Tab with Warning
// @namespace    thorg-dev
// @version      0.1
// @description  Auto-close specific tab with a countdown warning. This is to work with combination of using [thorg-server/open-dendron-note-link](thorg://notes/1xecclsw7dzk8wb3tfvf8at). Doc note for this note is at [Auto Close Note Tabs](thorg://notes/09wl0x9az0bnplt7xpk6bl7)
// @match        http://localhost:7567/notes/*
// @match        http://localhost:7567/dev/open-in/*
// @grant        none
// ==/UserScript==

// TODO: move under tools/tampermonkey dir
(function() {
    'use strict';

    // Create a message element
    const message = document.createElement("div");
    message.style.position = "fixed";
    message.style.left = "10px";
    message.style.bottom = "10px";
    message.style.padding = "20px";
    message.style.backgroundColor = "green";
    message.style.color = "white";
    message.style.zIndex = "10000";
    message.style.borderRadius = "5px";
    message.textContent = "This tab will close in 4 seconds.";

    // Append the message to the body
    document.body.appendChild(message);

    // Set timeout to close the tab and fade out the message
    setTimeout(() => {
        message.textContent = "Closing now...";
        setTimeout(() => {
            // eslint-disable-next-line no-console
            console.log('Closing the tab...');

            window.close(); // Close the tab
        }, 1500); // Give a brief moment for the final message
    }, 2500); // 2.5 seconds before updating message
})();
