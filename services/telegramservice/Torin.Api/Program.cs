using System.Text.Json.Serialization;
using Microsoft.AspNetCore.Diagnostics.HealthChecks;
using OpenTelemetry.Exporter;
using OpenTelemetry.Metrics;
using OpenTelemetry.Resources;
using OpenTelemetry.Trace;
using Serilog;
using TelegramService.Setting;
using Torin.Api.Infrastructure;
using Torin.Api.Runtime;
using Torin.Api.Services;
using Torin.Api.Settings;

var builder = WebApplication.CreateBuilder(args);

builder.Services.Configure<KafkaTopicsOptions>(builder.Configuration.GetSection("Kafka"));

builder.Services
    .AddOptions<ParseGroupOptions>()
    .Bind(builder.Configuration.GetSection("Parse"))
    .ValidateDataAnnotations()
    .ValidateOnStart();

builder.Services
    .AddOptions<WorkerOptions>()
    .Bind(builder.Configuration.GetSection("Worker"))
    .ValidateDataAnnotations()
    .ValidateOnStart();

builder.Services
    .AddOptions<PostgreStoreOptions>()
    .Bind(builder.Configuration.GetSection("Postgre"))
    .ValidateDataAnnotations()
    .ValidateOnStart();

builder.Host.UseSerilog((context, services, configuration) =>
{
    configuration
    .ReadFrom.Configuration(context.Configuration)
    .ReadFrom.Services(services);
});

builder.Services.AddHealthChecks();
builder.Services.AddSingleton<WorkerIdentity>();
builder.Services.AddSingleton<IHandlerRuntimeManager, HandlerRuntimeManager>();
builder.Services.AddSingleton<ICommandDispatcher, CommandDispatcher>();
builder.Services.AddSingleton<IPublisher, KafkaPublisher>();
builder.Services.AddSingleton<ITelegramSessionManager, TelegramSessionManager>();
builder.Services.AddHostedService<WorkerHeartbeatService>();
builder.Services.AddHostedService<WorkerCommandConsumer>();
builder.Services.AddHttpClient("managerService", client =>
{
    client.BaseAddress = new System.Uri(builder.Configuration["managerService:BaseUrl"]!);
    client.Timeout = TimeSpan.FromSeconds(30);
});

builder.Services.AddOpenTelemetry()
    .ConfigureResource(resource => resource
        .AddService(
            serviceName: "telegram-worker",
            serviceInstanceId: builder.Configuration["Worker:Id"]!))
    .WithTracing(tracing => tracing
        .AddAspNetCoreInstrumentation()
        .AddHttpClientInstrumentation()
        .AddSource(WorkerTelemetry.SourceName)
        .AddOtlpExporter())
    .WithMetrics(metrics => metrics
        .AddAspNetCoreInstrumentation()
        .AddHttpClientInstrumentation()
        .AddRuntimeInstrumentation()
        .AddProcessInstrumentation()
        .AddOtlpExporter());

var app = builder.Build();
app.MapHealthChecks("/health/live", new HealthCheckOptions
{
    Predicate = _ => false
});

app.MapHealthChecks("/health/ready");
app.Run();
