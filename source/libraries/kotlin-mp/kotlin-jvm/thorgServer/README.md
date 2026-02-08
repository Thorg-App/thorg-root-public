## Doc
[thorgServer](thorg://notes/pgk07rsl6qsjgbzlow6etgk)

## About

Thorg server using micronaut framework.

## Basics

### Main class
[Main Class](thorg://dev/find-first-anchor-point-and-open-in/intellij?searchString=anchor_point.HlheOvKo1Ng8qXH3MQlraCsK&fileTypes=kt)

### Run the local server
Inside the `${THORG_KOTLIN_JVM_ROOT}/thorgServer` directory:

If you haven't built it yet, build it with `./build.sh`

Look at [README_environment_variables.md](./README_environment_variables.md) for required environment variables.

Then you can run the server with:
```bash
./run.sh
```

There is also a `./build_and_run.sh` convenience script that does both build and run.

#### On successful run
On successful run you should see something like:
```
13:04:05.377 [main] INFO  io.micronaut.runtime.Micronaut - Startup completed in 621ms. Server Running: http://localhost:7567
<============-> 95% EXECUTING [11s]
> :thorgServer:run
```

### Test ping endpoint

```bash
./ping.sh
```

### Demo

[README_demo.md](./README_demo.md)

### To run some basic calls against API
Look at `shell/api` directory.

### Tail logs
```bash
./tail_server_log.sh
```

## README_environment_variables

[README_environment_variables.md](./README_environment_variables.md)

## README_micronaut

Readme that came out of the box from using micronaut cli: [README_micronaut.md](./README_micronaut.md)

## Debugger

- Right now configured to listen from `localhost` only for (security reasons) on port `5057` (to not clash with other debuggers that typically use `5005`)
