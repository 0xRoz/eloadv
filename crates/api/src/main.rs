use std::{env, error::Error, net::SocketAddr};
use tokio::{
    net::TcpListener,
    signal::{self, unix::SignalKind},
};

#[tokio::main]
async fn main() -> Result<(), Box<dyn Error>> {
    let address: SocketAddr = env::var("ELOADV_BIND")
        .unwrap_or_else(|_| "127.0.0.1:8080".into())
        .parse()?;
    let secure_cookie = env::var("ELOADV_SECURE_COOKIE")
        .unwrap_or_else(|_| "false".into())
        .parse::<bool>()?;
    if !secure_cookie && !address.ip().is_loopback() {
        return Err("a demonstração via HTTP deve escutar em um endereço local".into());
    }

    let listener = TcpListener::bind(address).await?;
    let mut terminate = signal::unix::signal(SignalKind::terminate())?;
    eprintln!(
        "EloADV demonstração disponível em {}",
        listener.local_addr()?
    );
    axum::serve(listener, eloadv_api::router(secure_cookie))
        .with_graceful_shutdown(async move {
            tokio::select! {
                _ = signal::ctrl_c() => {}
                _ = terminate.recv() => {}
            }
        })
        .await?;
    Ok(())
}
