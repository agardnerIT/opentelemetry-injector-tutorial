# Hands on with the OpenTelemetry Injector

This is the companion repo for this video: [https://youtu.be/AFHbhcciASQ](https://youtu.be/AFHbhcciASQ) You should consume this repo alongside the video.

This demo adds automatic tracing with zero code or startup parameter changes to your application code. We'll trace a simple Java-based calculator.

> Notes
> 1. In reality you'd use this on a VM to trace every process started on that VM - not inside a container. This tutorial uses a container because the injector isn't compatible with MacOS or Windows.
> 2. A lot of this is left as manual copy and paste to explain hte concepts. In reality, you'd bake this into your Dockerfile or a VM init script.
> 3. Definitely heed the warnings at the end of the video! The OpenTelemetry Injector is *very* early in its lifecycle - probably NOT one for production yet!

# Prerequisites

* Docker / Podman + Docker Compose

## Get a webhook.site URL

The calculator is special. It takes two numbers, adds them and calculates a result.
The result is shown in the console but ALSO sent (via HTTP POST) to a dummy endpoint (just to show that tracing works)

So we need an endpoint...

Go to `https://webhook.site` and copy the URL it gives you (from the page NOT the URL bar) and place it in the `.env` file.

## Start the Stack

```
docker compose up -d
```

## Setup application container

1. exec into the app container
3. Build the Java calculator app we'll use for the demo

```
docker exec -it calculator /bin/sh
cd /app
javac AddNumbers.java
```

## Run calculator with no tracing

Run `java AddNumbers` and enter two digits of your choice.
Check that the output made it's way to your webhook.site tab.

## Add tracing

First, tail the collector logs. Open a new terminal and run:

```
docker logs -f otel-collector
```

It should be sitting waiting for telemetry with not much output.

Download the OpenTelemetry injector:

```
apt update
apt install wget -y
wget https://github.com/open-telemetry/opentelemetry-injector/releases/download/v0.1.0/opentelemetry-injector_0.1.0_arm64.deb
apt install ./opentelemetry-injector_0.1.0_arm64.deb
```

Now add the tracing using `LD_PRELOAD` (explained in the video), set the OTEL service name and the collector endpoint.
Then run the app again:

```
export LD_PRELOAD=/usr/lib/opentelemetry/libotelinject.so
export OTEL_SERVICE_NAME=calculator
export OTEL_EXPORTER_OTLP_ENDPOINT=http://otel-collector:4318
java AddNumbers
```

Check `webhook.site` again and you should see a send result.

Check the collector logs and you should see lots of new output. That's the telemetry getting to the collector!

## (optional) Send Data to Dynatrace

Tear down the existing stack:

```
docker compose down
```

If you don't already have a Dynatrace environment, sign up for a [free trial here](https://dt-url.net/trial)

In Dynatrace, press `ctrl` (or command) + `K` and search for `Access Tokens`

Create an access token with `ingest metrics` and `ingest opentelemetry traces` permissions.

Open `.env.dynatrace` and replace the dummy token with your API token (DO NOT COMMIT THIS FILE TO GIT!)

Also replace `abc12345` with your tenant ID (the first part of your Dynatrace URL.

Now start the Dynatrace stack:

```
docker compose -f docker-compose.dynatrace.yaml up -d
```

Same as before, exec into the app container and install everything:

```
docker exec -it calculator /bin/sh
cd /app
javac AddNumbers.java
apt update
apt install wget -y
wget https://github.com/open-telemetry/opentelemetry-injector/releases/download/v0.1.0/opentelemetry-injector_0.1.0_arm64.deb
apt install ./opentelemetry-injector_0.1.0_arm64.deb
export LD_PRELOAD=/usr/lib/opentelemetry/libotelinject.so
export OTEL_SERVICE_NAME=calculator
export OTEL_EXPORTER_OTLP_ENDPOINT=http://otel-collector:4318
java AddNumbers
```

## Automate container (or VM) wide

Let's make it so that ANY process starting in the container is automatically traced.

First, unset the LD_PRELOAD variable from before to prove that is no longer active:

```
export LD_PRELOAD=
echo $LD_PRELOAD  // This should be empty
```

Now add the OpenTelemetry library to `/etc/ld.so.preload` which will be read every time a process starts.

```
echo /usr/lib/opentelemetry/libotelinject.so >> /etc/ld.so.preload
```

Now just start the calculator as normal and the telemetry will automatically happen!

```
java AddNumbers
```
