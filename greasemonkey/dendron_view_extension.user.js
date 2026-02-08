// ==UserScript==
// @name         ThorgDev-Dendron WebView Extension
// @version      1.0
// @description  Enables searching for code that is linked to the note (using GitLab Search). Enables backlinking behavior from documentation to code.
// @author       Nickolay
// @match        http://localhost:7567/*
// @require https://ajax.googleapis.com/ajax/libs/jquery/3.4.1/jquery.min.js
// @run-at document-end
// @grant        GM_openInTab
// ==/UserScript==

(function () {
    'use strict';

    const contentHolder = document.getElementsByClassName('ant-layout-footer');

    /** Get the current noteId for from the URL. null if no note id is found
     *  (null is the expected case at root note). */
    function getCurrentNoteId() {
        const currentUrl = window.location.href;
        let matched = currentUrl.match(/notes\/(.*)\//);

        if (matched === null || matched === undefined || matched.length === 0) {
            console.log(`No note id found in url: ${currentUrl}`);
            return null;
        }

        return matched[1];
    }

    /**
     * Gitlab search right now doesn't seem to work well with search ANY and
     * doesn't seem to allow selecting multiple projects in one go, so we will
     * split up our three repos into three separate searches.
     * */
    const GitLabRepos = {
        /** https://gitlab.com/vintrin/thorg-root */
        ThorgRoot: {
            projectId: "42443740",
            displayName: "Root Repo"
        },
        /** https://gitlab.com/vintrin/thorg-vault-private */
        ThorgVaultPrivate: {
            projectId: "42100055",
            displayName: "Note Vault",
        },
        /** https://gitlab.com/vintrin/sandbox-kotlin-thorg */
        SandboxKotlinThorg: {
            projectId: "42390525",
            displayName: "Sandbox Repo"
        }
    }

    /** Create buttons at the bottom of Dendron view which will open gitlab code view.*/
    Object.values(GitLabRepos).forEach((repo) => {
        $(`<div><button>${repo.displayName} Code Search</button></div>`)
            .insertBefore(contentHolder)
            .click(() => {
                const noteId = getCurrentNoteId();

                if (noteId === null) {
                    console.log(`No note id found, not searching for code.`);
                } else {
                    console.log(`Note id: ${noteId}`);
                    const searchLink = `https://gitlab.com/search?search=${noteId}&search_code=true&project_id=${repo.projectId}`;
                    console.log(`Opening search link: ${searchLink}`);

                    GM_openInTab(searchLink);
                }
            });
    });
})();
