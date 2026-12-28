#!/bin/bash

set -e

echo "Creating topics..."

kafka-topics \
  --create \
  --if-not-exists \
  --topic logs_handlers \
  --partitions 6 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.bytes=21474836480 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic writer_metrics \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=3600000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic admin_chats \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic admin_chats.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic chat \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic chat.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic gifts \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic gifts.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic messages \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic messages.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic messages_entities \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic messages_entities.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic messages_properties \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic messages_properties.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic reactions \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic reactions.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic reactions_general \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic reactions_general.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic task_chats \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic task_chats.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic user \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic user.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic word_group_all \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=604800000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic word_group_all.DLT \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=2592000000 \
  --config max.message.bytes=5242880 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic debezium.base_data.chat \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic debezium.base_data.user \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic outbox.event.handler \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic outbox.event.session \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092

kafka-topics \
  --create \
  --if-not-exists \
  --topic __debezium-heartbeat.outbox \
  --partitions 1 \
  --replication-factor 1 \
  --config retention.ms=86400000 \
  --config cleanup.policy=delete \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic telegram.events \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic worker.events \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092
  
kafka-topics \
  --create \
  --if-not-exists \
  --topic writer.events \
  --partitions 3 \
  --replication-factor 1 \
  --config segment.bytes=1073741824 \
  --config retention.ms=172800000 \
  --bootstrap-server kafka:29092

echo "Topics created"