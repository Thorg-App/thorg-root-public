## Quick highlight (run this command to publish local view)
```
thorg-root.dendron-notes.publish-local-webview
```

## About

This Dendron workspace which will have our `thorg-vault-private` vault linked as git submodule is added here primarily for
two reasons:

1. To enable easy local publishing of our Dendron notes as a website locally (to enable easily linking from diagrams to
   notes).
2. To enable refactoring of notes along with code if we need to do some find and replace.

## To publish local view 
```bash
thorg-root.dendron-notes.publish-local-webview
```
It should perform all the required initialization steps, and publish webview.

There is also quicker version of publishing command that is not as robust but is a bit faster:
```bash
thorg-root.dendron-notes.publish-local-webview-quick
```

## To initialize the git submodule (thorg-vault-private)
Run the following:
```bash
thorg-root.dendron-notes.init-dendron-notes
```

## To start webview that is already published
While `thorg-root.dendron-notes.publish-local-webview` command will also start a webview it could be of use to restart the already published webview without having to re-generate webpages. In that case you can run the following command:

```bash
thorg-root.dendron-notes.start-web-view
```
