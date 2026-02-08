This is a README for `dendron-notes.tar.gz` tarball file that is created with `thorg-root.dendron-notes.create-tarball-of-webview` 

### To extract and run web-view
Run the following commands to get extract `dendron-notes.tar.gz` and run python server on your local machine.

```shell
    mkdir "./thorg-vault-webview" > /dev/null 2>&1
    tar xzf dendron-notes.tar.gz -C ./thorg-vault-webview
    cd ./thorg-vault-webview
    
    # `python --version` should return 3.x for the following command to work.
    # If you don't have python 3.x on your MAC use home brew to install python 3.x 
    # to be your default python.
    python -m http.server 7567 --bind 127.0.0.1
```

After running this you should get http://localhost:7567/ to be operational and should be able to access onboarding note at [Onboarding](http://localhost:7567/notes/zvrcr772842hxpjz7buqg1o)
