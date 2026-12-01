# Milestone 7: Deploy to AWS

**Goal:** Pulse runs on AWS, cheaply and safely. This milestone is also hands-on practice for the AWS Solutions Architect – Associate exam (SAA-C03). Every step maps to an exam topic.

**What you'll learn:** IAM (users, roles, MFA), EC2, security groups, ECR, RDS, Systems Manager (Session Manager and Parameter Store), budgets, and deploying from GitHub Actions with OIDC.

**Read first:**
- [AWS Free Tier](https://aws.amazon.com/free/). Check the current terms; they changed in 2025 and may change again.
- [AWS Well-Architected: the 6 pillars](https://docs.aws.amazon.com/wellarchitected/latest/framework/the-pillars-of-the-framework.html). You only need the overview.

## Two options

| | A: one EC2 server with Docker Compose | B: ECS Fargate + RDS + load balancer |
|---|---|---|
| Cost | about €0–10 a month | about €30–50 a month if left running |
| Effort | 1–2 evenings | 3–4 evenings |
| Exam value | good | very good |

**Do A.** Try B only if you have time, then tear it down once you have screenshots.

---

## Step 1: Account safety (before anything else)

1. Turn on MFA for the root user. Then stop using the root user.
2. Create an admin user for daily work through IAM Identity Center, or an IAM user with MFA.
3. Create a budget in **AWS Budgets**: $5 a month, emailing you at 80%. Do this before you create any resources.

**Exam topics:** root user best practices, least privilege, users vs roles.

## Step 2: Push the image to ECR

Create an ECR repository called `pulse`. Build the image and push it with the commands from the console's "View push commands" button. Read each command and understand what it does.

If your Mac has Apple silicon, build for the server's CPU type: `docker buildx build --platform linux/arm64` for a Graviton `t4g` instance, or `linux/amd64` for `t3`.

## Step 3: The EC2 instance

- Amazon Linux 2023, a small instance type (`t4g.small` or `t3.micro`; check what the free tier covers).
- Attach an **IAM instance role** with two managed policies: `AmazonSSMManagedInstanceCore` (log in without SSH) and `AmazonEC2ContainerRegistryReadOnly` (pull from ECR).
- **Security group:** allow inbound 80 from anywhere and nothing else. No port 22: log in with **Session Manager** instead. Postgres, Prometheus and Grafana are never public.
- In user data or by hand: install Docker and the compose plugin.

**Exam topics:** instance roles vs access keys (never put keys on a server), security groups vs network ACLs, Session Manager vs a bastion host.

## Step 4: The database

Choose one, and write down why:

- **Postgres container with a volume on the instance.** Cheapest; you handle backups yourself.
- **RDS for PostgreSQL** (`db.t4g.micro`, a single zone, check the free tier). Allow access through a security-group-to-security-group rule: the database accepts connections on 5432 only from the EC2 instance's security group. This is a classic exam question.

**Exam topics:** RDS Multi-AZ (high availability) vs read replicas (read scaling), automated backups and snapshots.

## Step 5: Secrets

Store the database password in **SSM Parameter Store** as a `SecureString`. At startup, read it with the AWS CLI (the instance role allows it) and pass it to the container as an environment variable. Never commit it.

**Exam topics:** Parameter Store vs Secrets Manager (cost and automatic rotation).

## Step 6: Run it

Write a `compose.prod.yaml` with no published ports except the app's, and no Grafana or Prometheus exposed. Run `docker compose -f compose.prod.yaml up -d`. Then open `http://<public-ip>/actuator/health`.

Bonus: put Caddy in front for automatic HTTPS, if you have a domain.

## Step 7 (stretch): Deploy from GitHub Actions

- Create an IAM role that GitHub Actions can assume through **OIDC**. No long-lived access keys are stored in GitHub.
- On each push to `main`: build the image, push it to ECR, then use `aws ssm send-command` to make the instance pull and restart.

**Exam topic:** identity federation, and why OIDC beats stored keys.

## Step 8: Costs and cleanup

Check the billing page a week later. If you tried option B, delete the load balancer, ECS service and RDS instance once you have screenshots.

## Done when

- [ ] Pulse runs on AWS and `/actuator/health` answers publicly
- [ ] No SSH port open, no access keys on the server, no secrets in git
- [ ] The budget alarm is set
- [ ] An AWS architecture diagram is in the README
- [ ] Commits, for example `build: production compose file`, `docs: AWS deployment`, `ci: deploy to EC2 via SSM` (stretch)

## Interview and exam questions

- Why an instance role instead of access keys?
- What's the difference between a security group and a network ACL?
- When would you choose Fargate over EC2?
- What's the difference between RDS Multi-AZ and a read replica?
- How does GitHub Actions authenticate to AWS without stored keys?
