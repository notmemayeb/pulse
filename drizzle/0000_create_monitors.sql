CREATE TYPE "public"."http_method" AS ENUM('GET', 'HEAD');--> statement-breakpoint
CREATE TABLE "monitors" (
	"id" uuid PRIMARY KEY DEFAULT uuidv7() NOT NULL,
	"name" text NOT NULL,
	"url" text NOT NULL,
	"method" "http_method" DEFAULT 'GET' NOT NULL,
	"expected_status" integer DEFAULT 200 NOT NULL,
	"interval_sec" integer DEFAULT 60 NOT NULL,
	"timeout_ms" integer DEFAULT 5000 NOT NULL,
	"created_at" timestamp with time zone DEFAULT now() NOT NULL,
	CONSTRAINT "expected_status_range" CHECK ("monitors"."expected_status" between 100 and 599),
	CONSTRAINT "interval_sec_min" CHECK ("monitors"."interval_sec" >= 10),
	CONSTRAINT "timeout_ms_range" CHECK ("monitors"."timeout_ms" between 100 and 30000)
);
