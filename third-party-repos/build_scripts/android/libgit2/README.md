## To build libgit2 for Android
You need to define a few environment variables. (the scripts should tell you if you forget to define these variables)

### THORG_ROOT
THORG_ROOT: The root directory of this GIT repository (/usr/local/workplace/thorg-root) you should already have it defined in your environment. But if you are building from a fresh shell, you need to define it.
```
export THORG_ROOT=/usr/local/workplace/thorg-root
```
### ANDROID_TARGET_ABI
ANDROID_TARGET_ABI: The target ABI that you want to build for. 
```
# Example:
export ANDROID_TARGET_ABI=arm64-v8a
```

### ANDROID_API_LEVEL
- ANDROID_API_LEVEL: The API level you want to build for.   
```
# Example:
export ANDROID_API_LEVEL=28
```
