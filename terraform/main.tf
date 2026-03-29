terraform {
  required_version = ">= 1.6"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

locals {
  prefix = "${var.project_name}-${var.environment}"

  services = {
    api-gateway          = { port = 8000 }
    customer-service     = { port = 8081 }
    wallet-service       = { port = 8082 }
    transaction-service  = { port = 8083 }
    notification-service = { port = 8084 }
  }
}
