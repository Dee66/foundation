terraform {
  required_version = ">= 1.6.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }

  backend "s3" {
    bucket = "acmebank-terraform-state"
    key    = "customer-onboarding/terraform.tfstate"
    region = "af-south-1"
  }
}

provider "aws" {
  region = var.aws_region
}

# ─── Variables ────────────────────────────────────────────────────────────────

variable "aws_region" {
  description = "AWS region to deploy into"
  type        = string
  default     = "af-south-1"
}

variable "environment" {
  description = "Deployment environment (dev, staging, prod)"
  type        = string
  default     = "dev"
}

variable "app_image" {
  description = "Docker image URI for the customer-onboarding service"
  type        = string
}

variable "db_password" {
  description = "RDS master password (stored in Secrets Manager, not in tfstate)"
  type        = string
  sensitive   = true
}

# ─── ECS Cluster ─────────────────────────────────────────────────────────────

resource "aws_ecs_cluster" "onboarding" {
  name = "customer-onboarding-${var.environment}"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }

  tags = {
    Environment = var.environment
    Service     = "customer-onboarding"
  }
}

# ─── ECS Task Definition (Fargate) ───────────────────────────────────────────

resource "aws_ecs_task_definition" "onboarding" {
  family                   = "customer-onboarding"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = "2048"  # 2 vCPU
  memory                   = "4096"  # 4 GB

  execution_role_arn = aws_iam_role.ecs_execution.arn
  task_role_arn      = aws_iam_role.ecs_task.arn

  container_definitions = jsonencode([
    {
      name      = "customer-onboarding"
      image     = var.app_image
      essential = true
      portMappings = [
        {
          containerPort = 8080
          protocol      = "tcp"
        }
      ]
      environment = [
        { name = "SPRING_PROFILES_ACTIVE", value = var.environment },
        { name = "SERVER_PORT", value = "8080" }
      ]
      secrets = [
        {
          name      = "SPRING_DATASOURCE_URL"
          valueFrom = aws_secretsmanager_secret.db_url.arn
        },
        {
          name      = "SPRING_DATASOURCE_PASSWORD"
          valueFrom = aws_secretsmanager_secret.db_password.arn
        }
      ]
      logConfiguration = {
        logDriver = "awslogs"
        options = {
          awslogs-group         = "/ecs/customer-onboarding"
          awslogs-region        = var.aws_region
          awslogs-stream-prefix = "ecs"
        }
      }
    }
  ])

  tags = {
    Environment = var.environment
    Service     = "customer-onboarding"
  }
}

# ─── ECS Service ─────────────────────────────────────────────────────────────

resource "aws_ecs_service" "onboarding" {
  name            = "customer-onboarding"
  cluster         = aws_ecs_cluster.onboarding.id
  task_definition = aws_ecs_task_definition.onboarding.arn
  desired_count   = 2
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = data.aws_subnets.private.ids
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = false
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.onboarding.arn
    container_name   = "customer-onboarding"
    container_port   = 8080
  }

  tags = {
    Environment = var.environment
    Service     = "customer-onboarding"
  }
}

# ─── Application Load Balancer ────────────────────────────────────────────────

resource "aws_lb" "onboarding" {
  name               = "customer-onboarding-${var.environment}"
  internal           = true
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = data.aws_subnets.public.ids

  tags = {
    Environment = var.environment
    Service     = "customer-onboarding"
  }
}

resource "aws_lb_target_group" "onboarding" {
  name        = "onboarding-${var.environment}"
  port        = 8080
  protocol    = "HTTP"
  vpc_id      = data.aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/actuator/health"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 30
    timeout             = 5
  }
}

resource "aws_lb_listener" "https" {
  load_balancer_arn = aws_lb.onboarding.arn
  port              = 443
  protocol          = "HTTPS"

  default_action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.onboarding.arn
  }
}

# ─── RDS PostgreSQL ───────────────────────────────────────────────────────────

resource "aws_db_instance" "onboarding" {
  identifier             = "customer-onboarding-${var.environment}"
  engine                 = "postgres"
  engine_version         = "16.2"
  instance_class         = "db.t3.micro"
  allocated_storage      = 20
  max_allocated_storage  = 100
  storage_type           = "gp3"
  storage_encrypted      = true

  db_name  = "onboarding"
  username = "onboarding_app"
  password = var.db_password

  vpc_security_group_ids = [aws_security_group.rds.id]
  db_subnet_group_name   = aws_db_subnet_group.onboarding.name

  multi_az               = false
  skip_final_snapshot    = true
  deletion_protection    = false  # set true in prod

  backup_retention_period = 7
  backup_window           = "03:00-04:00"
  maintenance_window      = "sun:04:00-sun:05:00"

  tags = {
    Environment = var.environment
    Service     = "customer-onboarding"
  }
}

resource "aws_db_subnet_group" "onboarding" {
  name       = "customer-onboarding-${var.environment}"
  subnet_ids = data.aws_subnets.private.ids
}

# ─── Secrets Manager ──────────────────────────────────────────────────────────

resource "aws_secretsmanager_secret" "db_url" {
  name        = "customer-onboarding/${var.environment}/db-url"
  description = "JDBC URL for the onboarding RDS instance"
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret" "db_password" {
  name        = "customer-onboarding/${var.environment}/db-password"
  description = "RDS master password for the onboarding database"
  recovery_window_in_days = 7
}

resource "aws_secretsmanager_secret" "app_secrets" {
  name        = "customer-onboarding/${var.environment}/app-secrets"
  description = "Application-level secrets (JWT signing key, eKYC API credentials)"
  recovery_window_in_days = 7
}

# ─── IAM Roles ───────────────────────────────────────────────────────────────

resource "aws_iam_role" "ecs_execution" {
  name = "customer-onboarding-ecs-execution-${var.environment}"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ecs-tasks.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role" "ecs_task" {
  name = "customer-onboarding-ecs-task-${var.environment}"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ecs-tasks.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

# ─── Security Groups ─────────────────────────────────────────────────────────

resource "aws_security_group" "alb" {
  name        = "customer-onboarding-alb-${var.environment}"
  description = "ALB security group for customer-onboarding"
  vpc_id      = data.aws_vpc.main.id
}

resource "aws_security_group" "ecs" {
  name        = "customer-onboarding-ecs-${var.environment}"
  description = "ECS task security group for customer-onboarding"
  vpc_id      = data.aws_vpc.main.id
}

resource "aws_security_group" "rds" {
  name        = "customer-onboarding-rds-${var.environment}"
  description = "RDS security group for customer-onboarding"
  vpc_id      = data.aws_vpc.main.id
}

# ─── Data Sources ──────────────────────────────────────────────────────────────

data "aws_vpc" "main" {
  filter {
    name   = "tag:Name"
    values = ["acmebank-${var.environment}"]
  }
}

data "aws_subnets" "private" {
  filter {
    name   = "tag:Tier"
    values = ["private"]
  }
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.main.id]
  }
}

data "aws_subnets" "public" {
  filter {
    name   = "tag:Tier"
    values = ["public"]
  }
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.main.id]
  }
}

# ─── Outputs ─────────────────────────────────────────────────────────────────

output "alb_dns_name" {
  description = "DNS name of the Application Load Balancer"
  value       = aws_lb.onboarding.dns_name
}

output "rds_endpoint" {
  description = "RDS endpoint address"
  value       = aws_db_instance.onboarding.address
  sensitive   = true
}

output "ecs_cluster_name" {
  description = "ECS cluster name"
  value       = aws_ecs_cluster.onboarding.name
}
