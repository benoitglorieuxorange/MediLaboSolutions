# Getting Started

### Docker Compose

Define `JWT_SECRET` in your environment or in a local `.env` file. It must
match the secret used by the other services and contain at least 32 bytes for
HS256. Then start the application and its MongoDB database:

```bash
docker compose up --build -d
```

The API is available on port 8083 (override with `BACK_NOTE_PORT`). MongoDB
is accessible only to the Compose services and its data persists in the
`mongo-data` volume. `APP_MODE` defaults to `MOCKUP`; in that mode, back-case
must be running before startup to populate demonstration notes. Set `APP_MODE`
to `PROD` to disable seeding. Leave `APP_RESET` as `false` to retain existing
notes; setting it to `true` deletes and recreates them in `MOCKUP` mode.

By default, back-case and back-process are reached on the Docker host at ports
8082 and 8084. Override `CASE_URL` and `PROCESS_URL` if they run elsewhere.
Stop the containers with `docker compose down`; the database volume is retained.

### Reference Documentation
For further reference, please consider the following sections:

* [Official Apache Maven documentation](https://maven.apache.org/guides/index.html)
* [Spring Boot Maven Plugin Reference Guide](https://docs.spring.io/spring-boot/4.1.2/maven-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/4.1.2/maven-plugin/build-image.html)
* [MongoDB](https://docs.spring.io/spring-boot/4.1.2/reference/data/nosql.html#data.nosql.mongodb)
* [Spring Web](https://docs.spring.io/spring-boot/4.1.2/reference/web/servlet.html)

### Guides
The following guides illustrate how to use some features concretely:

* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)

### Maven Parent overrides

Due to Maven's design, elements are inherited from the parent POM to the project POM.
While most of the inheritance is fine, it also inherits unwanted elements like `<license>` and `<developers>` from the parent.
To prevent this, the project POM contains empty overrides for these elements.
If you manually switch to a different parent and actually want the inheritance, you need to remove those overrides.
