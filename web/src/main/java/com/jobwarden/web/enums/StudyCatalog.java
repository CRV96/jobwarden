package com.jobwarden.web.enums;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.Getter;

/**
 * What's worth studying for an interview on a technology, as the Study tab suggests it before the AI Assistant wrote
 * anything: found in the prep's topic and title, the job's title, its posting and its fit. The topics are the names
 * developers use, in English, as the documentation and the courses name them.
 */
@Getter
public enum StudyCatalog {

	JAVA("Java", "\\bjava\\b", "Collections and their complexity", "equals, hashCode and immutability",
			"Streams and lambdas", "Concurrency: threads, executors, CompletableFuture", "Virtual threads",
			"The JVM: memory and garbage collection", "Records, sealed classes and pattern matching", "Generics"),

	SPRING("Spring", "\\bspring\\b", "Dependency injection and bean scopes", "Spring Boot auto-configuration",
			"REST controllers with Spring MVC", "Spring Data JPA and transactions", "Spring Security",
			"Testing Spring Boot applications", "Configuration and profiles"),

	KAFKA("Kafka", "\\bkafka\\b", "Topics, partitions and offsets", "Consumer groups and rebalancing",
			"Producers: acks, retries and idempotence", "Delivery semantics and exactly-once", "Kafka Streams",
			"Schema Registry and Avro", "Consumer lag and monitoring"),

	JPA("JPA", "\\bjpa\\b|hibernate", "The persistence context and entity states", "The N+1 problem and fetching",
			"Lazy loading", "Optimistic and pessimistic locking"),

	SQL("SQL", "\\bsql\\b|postgres|mysql|mariadb|\\boracle\\b|relational database", "Joins and subqueries",
			"Indexes and query plans", "Transactions and isolation levels", "Normalization", "Window functions",
			"Locking and deadlocks"),

	MONGODB("MongoDB", "\\bmongo", "Documents and schema design", "Indexes in MongoDB", "The aggregation pipeline"),

	REDIS("Redis", "\\bredis\\b", "Redis data types", "Caching patterns and eviction", "Redis persistence"),

	ELASTICSEARCH("Elasticsearch", "elasticsearch|opensearch", "Indexes, shards and replicas",
			"Mappings and analyzers", "Queries and relevance"),

	RABBITMQ("RabbitMQ", "rabbitmq", "Exchanges, queues and bindings", "Acknowledgements and dead-lettering"),

	DOCKER("Docker", "\\bdocker\\b|container", "Images, layers and Dockerfiles", "Multi-stage builds",
			"Volumes and networking", "Docker Compose"),

	KUBERNETES("Kubernetes", "kubernetes|\\bk8s\\b|\\beks\\b|\\baks\\b|\\bgke\\b", "Pods, Deployments and Services",
			"ConfigMaps and Secrets", "Liveness and readiness probes", "Scaling and resource limits", "Ingress",
			"Helm"),

	AWS("AWS", "\\baws\\b|amazon web services", "EC2, ECS and Lambda", "S3 and storage classes",
			"IAM roles and policies", "VPC networking", "SQS and SNS", "RDS and DynamoDB"),

	AZURE("Azure", "\\bazure\\b", "App Service and Azure Functions", "Microsoft Entra ID", "Azure Kubernetes Service",
			"Cosmos DB"),

	GCP("Google Cloud", "\\bgcp\\b|google cloud", "Cloud Run and GKE", "BigQuery", "Pub/Sub", "IAM on Google Cloud"),

	TERRAFORM("Terraform", "terraform|infrastructure as code", "Terraform state and backends", "Terraform modules",
			"Plan and apply"),

	MICROSERVICES("Microservices", "microservice", "Service boundaries", "Synchronous and asynchronous communication",
			"Sagas and distributed transactions", "Circuit breakers and retries", "API gateways",
			"Observability: logs, metrics and traces"),

	SYSTEM_DESIGN("System design", "system design|distributed system|scalab|high.availability", "Load balancing",
			"Caching strategies", "Sharding and replication", "The CAP theorem", "Rate limiting",
			"Message queues and back pressure"),

	REST("REST APIs", "\\brest\\b|restful|\\bapis?\\b", "HTTP methods and status codes", "Idempotency",
			"API versioning", "Pagination", "OpenAPI"),

	GRAPHQL("GraphQL", "graphql", "Schemas, queries and mutations", "Resolvers and the N+1 problem"),

	SECURITY("Security", "security|oauth|owasp|\\bjwt\\b", "The OWASP Top 10", "OAuth 2 and OpenID Connect",
			"JSON Web Tokens", "Hashing and encryption"),

	TESTING("Testing", "\\btest|\\btdd\\b|junit|quality assurance", "Unit and integration tests",
			"Mocking with Mockito", "Testcontainers", "Test-driven development"),

	OBSERVABILITY("Observability", "observability|prometheus|grafana|opentelemetry|monitoring",
			"Metrics, logs and traces", "Prometheus and Grafana", "OpenTelemetry"),

	CI_CD("CI/CD", "ci/cd|continuous (integration|delivery|deployment)|jenkins|github actions|gitlab",
			"Build pipelines", "Deployment strategies: blue-green and canary"),

	GIT("Git", "\\bgit\\b", "Branching and merging", "Rebase or merge", "Resolving conflicts"),

	LINUX("Linux", "linux|\\bbash\\b|\\bshell\\b", "Processes and signals", "File permissions",
			"Shell scripting"),

	KOTLIN("Kotlin", "kotlin", "Null safety", "Coroutines", "Data classes and sealed classes"),

	JAVASCRIPT("JavaScript", "javascript|ecmascript|\\bjs\\b", "Closures and scope", "The event loop",
			"Promises and async/await", "Prototypes and this", "ES modules"),

	TYPESCRIPT("TypeScript", "typescript", "Types and interfaces", "Generics in TypeScript",
			"Union types and narrowing", "Utility types"),

	REACT("React", "\\breact\\b", "Components, props and state", "Hooks: useState and useEffect",
			"Rendering and reconciliation", "State management", "Performance: memo and keys"),

	ANGULAR("Angular", "angular", "Components and modules", "Dependency injection in Angular", "RxJS observables",
			"Change detection"),

	VUE("Vue", "\\bvue", "The Composition API", "Reactivity in Vue", "Pinia"),

	NODE("Node.js", "node\\.?js|\\bnode\\b", "The Node.js event loop", "Streams in Node.js", "Express middleware",
			"Errors in async code"),

	PYTHON("Python", "python|django|flask|fastapi", "Data structures and comprehensions", "Generators and iterators",
			"Decorators", "The GIL and concurrency", "Packaging and virtual environments"),

	GO("Go", "golang|(?-i:\\bGo\\b)", "Goroutines and channels", "Interfaces in Go", "Errors in Go",
			"The context package"),

	DOTNET(".NET", "\\.net\\b|dotnet|c#|asp\\.net", "LINQ", "async/await and tasks", "Dependency injection in ASP.NET Core",
			"Entity Framework Core", "Garbage collection and IDisposable"),

	ALGORITHMS("Algorithms", "algorithm|data structure|leetcode|coding (interview|challenge)", "Big-O complexity",
			"Arrays, hash maps and sets", "Trees and graphs", "Sorting and searching", "Dynamic programming",
			"Two pointers and sliding window"),

	DATA("Data engineering", "\\bspark\\b|airflow|\\betl\\b|data pipeline|data warehouse|snowflake|dbt",
			"Batch and stream processing", "Data modeling for analytics", "Apache Spark", "Orchestrating pipelines"),

	AGILE("Agile", "\\bagile\\b|scrum|kanban", "Scrum roles and ceremonies", "Estimating work", "Kanban");

	/** What the topics are about, as the suggestion says. */
	private final String technology;

	/** Where it's mentioned: a whole word, whatever the case, unless the pattern says otherwise. */
	private final Pattern mentioned;

	/** What's worth studying on it, the most asked first. */
	private final List<String> topics;

	StudyCatalog(String technology, String mentioned, String... topics) {
		this.technology = technology;
		this.mentioned = Pattern.compile(mentioned, Pattern.CASE_INSENSITIVE);
		this.topics = List.of(topics);
	}

	/**
	 * @return where in the text it's first mentioned, or -1 when it isn't
	 */
	public int mentionedAt(String text) {
		Matcher found = this.mentioned.matcher(text);
		return found.find() ? found.start() : -1;
	}

}
