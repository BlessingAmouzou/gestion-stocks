terraform {
  required_version = ">= 1.15, < 2.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = ">= 6.23, < 7.0"
    }
  }
}

provider "aws" {
  region = "us-east-2"
}

variable "admin_ipv4" {
  description = "Adresse IPv4 publique autorisee pour SSH"
  type        = string

  validation {
    condition     = can(cidrnetmask("${var.admin_ipv4}/32"))
    error_message = "Fournir une adresse IPv4 sans suffixe /32."
  }
}

resource "aws_lightsail_key_pair" "administration" {
  name       = "gestion-stock-admin"
  public_key = file(pathexpand("~/.ssh/gestion-stock.pub"))
}

resource "aws_lightsail_instance" "application" {
  name              = "gestion-stock"
  availability_zone = "us-east-2a"
  blueprint_id      = "ubuntu_24_04"
  bundle_id         = "micro_3_0"
  key_pair_name     = aws_lightsail_key_pair.administration.name

  tags = {
    Projet        = "gestion-stock"
    Environnement = "demo"
    Gestion       = "terraform"
  }
}

resource "aws_lightsail_instance_public_ports" "application" {
  instance_name = aws_lightsail_instance.application.name

  port_info {
    protocol   = "tcp"
    from_port  = 22
    to_port    = 22
    cidrs      = ["${var.admin_ipv4}/32"]
    ipv6_cidrs = []
  }

  port_info {
    protocol   = "tcp"
    from_port  = 80
    to_port    = 80
    cidrs      = ["0.0.0.0/0"]
    ipv6_cidrs = []
  }

  port_info {
    protocol   = "tcp"
    from_port  = 443
    to_port    = 443
    cidrs      = ["0.0.0.0/0"]
    ipv6_cidrs = []
  }
}

resource "aws_lightsail_static_ip" "application" {
  name = "gestion-stock-ip"
}

resource "aws_lightsail_static_ip_attachment" "application" {
  static_ip_name = aws_lightsail_static_ip.application.name
  instance_name  = aws_lightsail_instance.application.name
}

output "adresse_ip" {
  value = aws_lightsail_static_ip.application.ip_address
}