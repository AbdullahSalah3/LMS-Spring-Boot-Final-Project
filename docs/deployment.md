# AWS EC2 deployment (production profile)

This walkthrough describes a deployment; it does not create AWS resources. Use an Ubuntu Server 24.04 LTS EC2 instance with at least 4 GiB RAM (for example, `t3.medium`) and enough disk for Docker images and Oracle data.

## 1. Provision and secure the instance

1. In your AWS account, launch an Ubuntu 24.04 LTS instance with 4 GiB or more RAM and an attached security group.
2. Allow inbound SSH (`22/tcp`) only from your administrator IP. Allow inbound LMS traffic (`8080/tcp`) only from the intended client networks or a fronting load balancer. Do not add inbound rules for `8081`, `1521`, or `6379`.
3. Connect using the instance key pair and update the OS:

   ```sh
   sudo apt update
   sudo apt upgrade -y
   ```

## 2. Install Docker Engine and Compose

Install Docker using the official Ubuntu repository instructions at <https://docs.docker.com/engine/install/ubuntu/>. Install the Compose plugin as well, then verify both commands:

```sh
sudo docker version
sudo docker compose version
```

Optionally add your deployment user to the `docker` group. Membership grants root-equivalent access to the host; use `sudo docker` instead if that is not acceptable.

## 3. Deploy the application

Clone the repository and enter its root:

```sh
git clone https://github.com/AbdullahSalah3/LMS-Spring-Boot-Final-Project.git
cd LMS-Spring-Boot-Final-Project
```

Create a private environment file and edit it on the instance:

```sh
cp .env.example .env
chmod 600 .env
openssl rand -hex 32
nano .env
```

Replace `DB_PASSWORD`, `JWT_SECRET`, and `INTERNAL_ASSISTANT_KEY` with independent random values. Set `CORS_ORIGIN` to the real client origin. Set `AI_API_KEY` from your chosen provider if live AI calls are required; the service starts with the key empty but assistant requests then return `503`. Keep `.env` off Git and restrict its permissions.

Build and start all services. The Compose file explicitly selects the `prod` profile for both applications:

```sh
sudo docker compose up --build -d
sudo docker compose ps
sudo docker compose logs --tail=100 lms-service assistant-service
curl --fail http://127.0.0.1:8080/actuator/health
```

The Oracle data and Redis data use named Docker volumes. Oracle and Redis bind only to loopback on the EC2 host; assistant port `8081` is available only to other containers. Publish only port `8080` through the EC2 security group, and preferably terminate TLS at a managed reverse proxy or load balancer.

## 4. Operations and updates

- Inspect health and logs with `sudo docker compose ps` and `sudo docker compose logs -f lms-service assistant-service`.
- Deploy an update with `git pull` followed by `sudo docker compose up --build -d`; verify both health checks before considering the rollout complete.
- Back up the `oracle-data` volume and `.env` through your approved encrypted backup process. Do not put secret values in shell history or logs.
- For a planned stop, use `sudo docker compose down`. Do not add `-v` unless you intend to delete the database and Redis volumes.

## Public URLs

- LMS base URL: `PENDING — set after an EC2 address or DNS name is assigned`.
- Public Swagger URL: `PENDING — http(s)://<assigned-host>/swagger-ui.html`.
- Assistant Swagger remains internal-only and is not published on the host.