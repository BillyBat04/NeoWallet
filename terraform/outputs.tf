output "alb_dns_name" {
  description = "Public DNS of the Application Load Balancer — use as the base URL for all API calls"
  value       = aws_lb.main.dns_name
}

output "ecr_repository_urls" {
  description = "ECR image URIs for each microservice (reference in CI/CD docker push)"
  value       = { for k, v in aws_ecr_repository.services : k => v.repository_url }
}

output "rds_endpoint" {
  description = "PostgreSQL host address (used by Spring Boot datasource URL)"
  value       = aws_db_instance.postgres.address
}

output "redis_endpoint" {
  description = "ElastiCache Redis host address"
  value       = aws_elasticache_cluster.redis.cache_nodes[0].address
}

output "ecs_cluster_name" {
  description = "ECS cluster name (used in GitHub Actions deploy step)"
  value       = aws_ecs_cluster.main.name
}
