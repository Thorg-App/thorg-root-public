This is the POC for getting `thorg://` URLs to be forwarded to the Thorg server for processing, by the MacOS.

Related note: [thorg-url (POC)](thorg://notes/njqp2y6jtjd83fm20rbta9w)

### Installation
```bash
${THORG_ROOT:?}/source/poc/thorg_url/install_thorg_url_handler.sh
```

### This is a POC
There a multiple things that we would want to differently before exporting this feature, including but not limited to:
- shell script will use zsh and hence source everything that is in .zshrc
- shell script has dependency on python.
- installation of script.
- logging is into a tmp file.
- Info.plist is overwritten with a snapshot copy (versions in it can get outdated).
