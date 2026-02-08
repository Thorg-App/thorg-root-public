## --------------------------------------------------------------------------------
# Verify environment variables are set:
if(NOT DEFINED ENV{C_COMPILER_PATH_ANDROID})
    message(FATAL_ERROR "You must set C_COMPILER_PATH_ANDROID environment variable")
endif()
if(NOT DEFINED ENV{CXX_COMPILER_PATH_ANDROID})
    message(FATAL_ERROR "You must set CXX_COMPILER_PATH_ANDROID environment variable")
endif()
if(NOT DEFINED ENV{CMAKE_FIND_ROOT_PATH_ENV})
    message(FATAL_ERROR "You must set CMAKE_FIND_ROOT_PATH_ENV environment variable")
endif()
if(NOT DEFINED ENV{OPENSSL_INCLUDE_DIR})
    message(FATAL_ERROR "You must set OPENSSL_INCLUDE_DIR environment variable")
endif()

##--------------------------------------------------------------------------------
SET(CMAKE_SYSTEM_NAME Linux)
SET(CMAKE_SYSTEM_VERSION Android)

SET(CMAKE_C_STANDARD 99)

SET(CMAKE_C_COMPILER   $ENV{C_COMPILER_PATH_ANDROID})
SET(CMAKE_CXX_COMPILER $ENV{CXX_COMPILER_PATH_ANDROID})
SET(CMAKE_FIND_ROOT_PATH $ENV{CMAKE_FIND_ROOT_PATH_ENV})

SET(CMAKE_FIND_ROOT_PATH_MODE_PROGRAM NEVER)
SET(CMAKE_FIND_ROOT_PATH_MODE_LIBRARY ONLY)
SET(CMAKE_FIND_ROOT_PATH_MODE_INCLUDE ONLY)


# --------------------------------------------------------------------------------
# Note: none of the below tries actually fixed the problem of function
# inline issue.  The only thing that worked was to adding inline
# workaround more info in http://localhost:7567/notes/063itudj2ekvxtjncv5uh2j/

# Try-1 of adding flags: Add the -std=gnu99 flag to enable use of the 'inline' keyword
# SET(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -std=gnu99")
# SET(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -std=gnu++11")

# Try-2 of adding flags:
# SET(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -std=c99")
# SET(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -std=gnu++11")

# Try-3 of adding flags:
SET(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -std=c99 -finline-functions")
SET(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -std=gnu++11")

include_directories($ENV{OPENSSL_INCLUDE_DIR})
