# Quarkus

Quarkus — это Java-фреймворк, созданный специально для **cloud-native** приложений: микросервисы, serverless-функции,
контейнеры, Kubernetes, GraalVM Native Image.

Он решает главную боль классического Java-стека:
**слишком “тяжёлые” сервисы с большим потреблением памяти и долгим стартом**, которые плохо живут в Kubernetes и
serverless-средах.

---

## Какие проблемы решает Quarkus

### 1. Медленный старт и “тяжёлые” JVM-сервисы

Классическое enterprise-Java:

* десятки секунд старта,
* сотни мегабайт RAM,
* плохо подходит для:

    * авто-масштабирования по запросу,
    * функций, живущих секунды/минуты,
    * плотной упаковки сервисов в один узел.

**Quarkus:**

* агрессивно сдвигает много работы со *времени запуска* на *время сборки* (build-time processing),
* оптимизирует DI, конфигурацию, JPA, REST и др. ещё при компиляции,
* даёт:

    * **очень быстрый холодный старт** (миллисекунды при native image),
    * **низкое потребление памяти** по сравнению с классическими Java-фреймворками.

---

### 2. Java в мире Kubernetes и Serverless

Типичный микросервис сейчас живёт:

* в Docker-контейнере,
* в Kubernetes / OpenShift,
* с авто-масштабированием по нагрузке.

Java туда подходит неидеально из-за:

* медленного старта pod’ов,
* большого footprint.

**Quarkus нативен для:**

* Docker / Podman (маленькие образы, быстрый старт),
* Kubernetes / OpenShift (готовые расширения, health-checks, config, secrets),
* serverless-платформ (Knative, FaaS, AWS Lambda и т.п. через адаптеры),
* облаков вообще (микросервисы, которые стартуют и умирают часто и быстро).

---

### 3. Сложность стека и интеграций

Quarkus пытается быть “battery-included” для современного Java-сервиса:

Из коробки (через расширения):

* REST (Jakarta REST, RESTEasy Reactive),
* реактивный стек (Mutiny, Vert.x),
* Data / JPA / Hibernate Reactive / Panache,
* Messaging (Kafka, AMQP и др.),
* Security / OIDC / JWT,
* Observability: OpenTelemetry, metrics, health, tracing,
* config profiles (dev / test / prod / k8s и т.д.).

Цель: **микросервис с продакшн-готовым стеком собирается минимальным количеством кода и конфигов**.

---

## Для чего Quarkus “нативен”

Кратко — Quarkus нативен для:

1. **Cloud-native микросервисов**

    * REST / gRPC сервисы,
    * event-driven (Kafka и др. брокеры),
    * API-шлюзы, backend-for-frontend, сервисы авторизации.

2. **Kubernetes / OpenShift**

    * deployment манифесты можно генерировать прямо из Quarkus,
    * встроенные health-checks,
    * знание о config maps / secrets,
    * маленькие образы → больше pod’ов на ноду.

3. **GraalVM Native Image**

    * сборка бинарника, который:

        * стартует за миллисекунды,
        * потребляет сильно меньше памяти, чем JVM-вариант,
    * идеален для:

        * serverless / FaaS,
        * CLI-утилит,
        * edge-сервисов.

4. **Реактивного и асинхронного программирования**

    * на базе Vert.x и Mutiny:

        * высокая пропускная способность,
        * низкие затраты на потоки,
        * удобный реактивный API для Java-разработчика.

---

## Когда выбирать Quarkus

Quarkus — хороший выбор, если вам нужно:

* Поднять **микросервис** с Java, который:

    * должен стартовать быстро,
    * крутиться в контейнерах,
    * жить в Kubernetes / OpenShift.
* Сделать **реактивный высоконагруженный сервис** на Java.
* Собирать **native image** (GraalVM) для:

    * serverless-функций,
    * CLI-утилит,
    * сервисов с жёсткими SLA по cold-start.
* Использовать знакомый Java-стек (JPA, REST, CDI), но в **современной “облачной” упаковке**.

---

## Быстрый старт (для полноты картины)

```bash
# dev-режим с live reload
./mvnw quarkus:dev

# обычная сборка JVM-образа
./mvnw package

# сборка native-образа (нужен GraalVM / native-image)
./mvnw package -Dquarkus.package.type=native
```
