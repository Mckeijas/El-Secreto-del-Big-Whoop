# Primera compilación del motor (Fase 0 / M0)

> **Hecha el 2-dic-2026:** compilación correcta en 7 min. Resultado en `docs/COMPATIBILIDAD.md` (B-001). Para volver a compilar basta con el paso 4.

Estado el 2-dic-2026: WSL2 instalado desde Windows (`wsl --install -d Ubuntu --no-launch`, código 0). Tras el primer reinicio el hipervisor no arrancaba porque al arranque de Windows le faltaba `hypervisorlaunchtype`. Se ha puesto `bcdedit /set {current} hypervisorlaunchtype auto` (con permiso del usuario; se deshace con `... off`). Tras el segundo reinicio el hipervisor ya arrancaba (`HypervisorPresent: True`), pero faltaba el servicio `vmcompute` de la Plataforma de máquina virtual. Tanto `wsl --install -d Ubuntu` (en el terminal del usuario) como `wsl --install --no-distribution` (elevado) terminaron con "los cambios se aplicarán una vez que se reinicie el sistema", y Ubuntu no llegó a instalarse. **Falta un tercer reinicio** y, después, volver a ejecutar `wsl --install -d Ubuntu`.

## Después de reiniciar

1. **Instalar Ubuntu** (PowerShell normal, no hace falta administrador):
   ```powershell
   wsl --install -d Ubuntu
   ```
   Se abre Ubuntu y pide **crear un usuario y una contraseña de Linux**. Los eliges tú; son solo de este Ubuntu. La contraseña se usa para `sudo`.
2. **Comprobar** que es WSL 2:
   ```powershell
   wsl -l -v
   ```
   Debe salir `Ubuntu ... Running|Stopped ... 2`.
3. **Preparar Ubuntu** (git, docker e imagen oficial del buildbot, ~1 GB). Dentro de Ubuntu:
   ```bash
   bash "/mnt/c/Proyecto/Big Whoop/tools/preparar_wsl.sh"
   ```
   La primera vez te añade al grupo `docker` y pide cerrar y volver a abrir Ubuntu. Después se ejecuta otra vez y termina descargando la imagen.
4. **Compilar** (la primera vez tarda: descarga las fuentes, el SDK de Android y Gradle):
   ```bash
   bash "/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh"
   ```

## Resultado esperado

- `app/src/main/jniLibs/arm64-v8a/libscummvm.so` y `libloader.so`
- `scummvm-glue/src/main/` (`java/`, `res/`, `assets/`): código Java, recursos y datos de ScummVM del mismo commit.
- `build-out/scummvm/BUILD_INFO.txt`: commit, imagen, duración, tamaños y motores incluidos. Se copian a `docs/COMPATIBILIDAD.md` (criterio de aceptación de A1).

El script **no genera ningún APK** (desde el 2-dic-2026). El APK se compila en Android Studio: ver `tools/ANDROID_STUDIO.md`.

## Si algo falla

- *"la virtualización no está habilitada"* después de reiniciar: activar Intel VT-x en la BIOS/UEFI. En este PC el firmware ya la marcaba como activa el 2-dic-2026.
- *Sin memoria al enlazar:* bajar los trabajos en paralelo, `JOBS=4 bash ".../build_scummvm_android.sh"`.
