## Testing
### Test from Browser
- First run `run-website.sh` to start the website.
- `./open-website.sh` (presumes you have `_web_browser` in you ENV).
  - Or just open `http://127.0.0.1:8000` in your browser.
- Check if requests are working
  - See in dev tools whether OPTIONS request has worked.

### Disable Cache in Browser
- What?: When testing this DISABLE Caching.
- How?: Chrome->Developer Tools->Network->Disable cache Checkbox
- Why?: So that OPTIONS response is not cached and the preflight request is sent every time.