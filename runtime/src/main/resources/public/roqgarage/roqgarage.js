/**
 * The element <roqgarage-player> turns the <audio> elements it contains into one playlist.
 *
 * It has no dependencies. Without JavaScript the native controls of each <audio> stay usable.
 *
 * Markup: each <audio src data-title data-artist data-seconds> is a track. The <li> around a track gets its own play
 * button and the class "rg-current" while selected.
 * Attributes: album, artwork (for the media controls of the operating system) and label-play, label-pause,
 * label-previous, label-next, label-seek (to translate the buttons).
 * Event: "roqgarage-track" bubbles when another track is selected, with { index, title, artist, src } as detail.
 */
const ICONS = {
  play: 'M7 4v16l13-8z',
  pause: 'M6 4h4v16H6zM14 4h4v16h-4z',
  previous: 'M6 5h2v14H6zM19 5v14l-10-7z',
  next: 'M16 5h2v14h-2zM5 5v14l10-7z',
};

const LABELS = { play: 'Play', pause: 'Pause', previous: 'Previous track', next: 'Next track', seek: 'Position' };

function formatTime(seconds) {
  const total = Math.floor(seconds) || 0;
  const [h, m, s] = [Math.floor(total / 3600), Math.floor(total / 60) % 60, String(total % 60).padStart(2, '0')];
  return h ? `${h}:${String(m).padStart(2, '0')}:${s}` : `${m}:${s}`;
}

function element(name, className, text) {
  const result = document.createElement(name);
  result.className = className;
  if (text) result.textContent = text;
  return result;
}

async function download(url) {
  const response = await fetch(url);
  if (!response.ok) throw new Error(`HTTP status ${response.status}`);
  return response.blob();
}

function setMediaAction(action, handler) {
  try {
    navigator.mediaSession.setActionHandler(action, handler);
  } catch {
    // Not every browser supports every action
  }
}

class RoqGaragePlayer extends HTMLElement {
  /** The player that owns the sound and the media keys: starting one player pauses the others. */
  static active = null;

  connectedCallback() {
    if (this.audio) return;
    const sources = [...this.querySelectorAll('audio')];
    if (!sources.length) return;

    this.tracks = sources.map((source) => ({
      src: source.src,
      title: source.dataset.title ?? '',
      artist: source.dataset.artist ?? '',
      seconds: Number(source.dataset.seconds) || 0,
      row: source.closest('li'),
    }));
    sources.forEach((source) => source.remove());

    this.audio = new Audio();
    this.audio.preload = 'none';
    this.buildControls();
    this.buildRowButtons();
    this.listen();
    this.select(0);
    this.classList.add('rg-ready');
  }

  disconnectedCallback() {
    // Also called when the element is moved, so only stop the sound
    this.audio?.pause();
  }

  label(name) {
    return this.getAttribute(`label-${name}`) ?? LABELS[name];
  }

  createButton(icon, className, onClick) {
    const button = element('button', className);
    button.type = 'button';
    button.innerHTML = `<svg viewBox="0 0 24 24" aria-hidden="true"><path d="${ICONS[icon]}"/></svg>`;
    button.setAttribute('aria-label', this.label(icon));
    button.addEventListener('click', onClick);
    return button;
  }

  buildControls() {
    this.playButton = this.createButton('play', 'rg-play', () => this.toggle());
    this.nowPlaying = element('span', 'rg-now');
    this.time = element('span', 'rg-time');
    this.seek = element('input', 'rg-seek');
    Object.assign(this.seek, { type: 'range', min: 0, step: 1, value: 0 });
    this.seek.setAttribute('aria-label', this.label('seek'));

    const controls = element('div', 'rg-controls');
    const line = element('div', 'rg-line');
    line.append(this.nowPlaying, this.time);
    const position = element('div', 'rg-position');
    position.append(line, this.seek);
    controls.append(this.playButton, position);
    if (this.tracks.length > 1) {
      this.previousButton = this.createButton('previous', 'rg-skip', () => this.skip(-1));
      this.nextButton = this.createButton('next', 'rg-skip', () => this.skip(1));
      controls.append(this.previousButton, this.nextButton);
    }
    this.prepend(controls);
  }

  buildRowButtons() {
    this.tracks.forEach((track, index) => {
      if (!track.row) return;
      track.button = this.createButton('play', 'rg-row-play', () => {
        if (index === this.index) this.toggle();
        else this.play(index);
      });
      track.row.prepend(track.button);
    });
  }

  listen() {
    const { audio, seek } = this;
    audio.addEventListener('play', () => this.showState());
    audio.addEventListener('pause', () => this.showState());
    audio.addEventListener('timeupdate', () => this.showTime());
    audio.addEventListener('durationchange', () => this.showTime());
    audio.addEventListener('ended', () => {
      if (this.index < this.tracks.length - 1) this.play(this.index + 1);
      else this.select(0);
    });
    audio.addEventListener('error', () => this.showState());

    // Don't move the handle away from the user while it is dragged
    seek.addEventListener('input', () => {
      this.seeking = true;
      this.showTime();
    });
    seek.addEventListener('change', () => {
      this.seeking = false;
      this.seekTo(Number(seek.value));
    });
  }

  get duration() {
    return Number.isFinite(this.audio.duration) ? this.audio.duration : this.tracks[this.index].seconds;
  }

  select(index) {
    this.index = index;
    this.pendingSeek = undefined;
    this.copying = undefined;
    const track = this.tracks[index];
    this.audio.src = track.src;
    if (this.copyUrl) URL.revokeObjectURL(this.copyUrl);
    this.copyUrl = undefined;
    this.nowPlaying.textContent = track.title;
    if (this.previousButton) {
      this.previousButton.disabled = index === 0;
      this.nextButton.disabled = index === this.tracks.length - 1;
    }
    this.seek.value = 0;
    this.showTime();
    this.showState();
    this.dispatchEvent(new CustomEvent('roqgarage-track', {
      bubbles: true,
      detail: { index, title: track.title, artist: track.artist, src: track.src },
    }));
  }

  play(index = this.index) {
    if (index !== this.index) this.select(index);
    if (RoqGaragePlayer.active !== this) {
      RoqGaragePlayer.active?.audio.pause();
      RoqGaragePlayer.active = this;
    }
    this.connectMediaSession();
    // Rejected when the source changes before playback starts, or when the file can't be loaded
    return this.audio.play().catch(() => this.showState());
  }

  toggle() {
    if (this.audio.paused) this.play();
    else this.audio.pause();
  }

  skip(offset) {
    const index = this.index + offset;
    if (index < 0 || index >= this.tracks.length) return;
    if (this.audio.paused) this.select(index);
    else this.play(index);
  }

  seekTo(seconds) {
    const { audio } = this;
    if (audio.readyState === 0) {
      // Nothing is loaded before the first play
      this.seekWhenLoaded(seconds);
    } else if (audio.seekable.length && audio.seekable.end(audio.seekable.length - 1) > 0) {
      audio.currentTime = seconds;
    } else {
      void this.seekInCopy(seconds);
    }
  }

  seekWhenLoaded(seconds) {
    const waiting = this.pendingSeek !== undefined;
    this.pendingSeek = seconds;
    this.showTime();
    if (waiting) return;
    this.audio.addEventListener('loadedmetadata', () => {
      const position = this.pendingSeek;
      this.pendingSeek = undefined;
      if (position !== undefined) this.seekTo(position);
    }, { once: true });
  }

  /** Browsers can only seek when the server supports range requests. If it doesn't, seek in a complete copy. */
  async seekInCopy(seconds) {
    const track = this.tracks[this.index];
    this.pendingSeek = seconds;
    this.showTime();
    if (this.copying === track) return;
    this.copying = track;
    try {
      const copy = await download(track.src);
      if (this.copying !== track) return;
      const playing = !this.audio.paused;
      const position = this.pendingSeek;
      this.pendingSeek = undefined;
      this.copyUrl = URL.createObjectURL(copy);
      this.audio.src = this.copyUrl;
      this.seekWhenLoaded(position);
      if (playing) this.play();
      else this.audio.preload = 'metadata';
    } catch {
      if (this.copying === track) this.pendingSeek = undefined;
    } finally {
      if (this.copying === track) this.copying = undefined;
      this.showTime();
    }
  }

  showTime() {
    const position = this.seeking ? Number(this.seek.value) : (this.pendingSeek ?? this.audio.currentTime);
    this.seek.max = Math.max(1, Math.floor(this.duration));
    if (!this.seeking) this.seek.value = position;
    const text = `${formatTime(position)} / ${formatTime(Math.round(this.duration))}`;
    this.time.textContent = text;
    this.seek.setAttribute('aria-valuetext', text);
    this.seek.style.setProperty('--rg-progress', `${(100 * position) / this.seek.max}%`);
  }

  showState() {
    const playing = !this.audio.paused;
    this.setIcon(this.playButton, playing);
    this.tracks.forEach((track, index) => {
      if (!track.row) return;
      const current = index === this.index;
      track.row.classList.toggle('rg-current', current);
      this.setIcon(track.button, current && playing, track.title);
    });
    if (RoqGaragePlayer.active === this && navigator.mediaSession) {
      navigator.mediaSession.playbackState = playing ? 'playing' : 'paused';
    }
  }

  setIcon(button, playing, title) {
    const icon = playing ? 'pause' : 'play';
    button.querySelector('path').setAttribute('d', ICONS[icon]);
    button.setAttribute('aria-label', title ? `${this.label(icon)}: ${title}` : this.label(icon));
  }

  connectMediaSession() {
    if (!navigator.mediaSession) return;
    const { title, artist } = this.tracks[this.index];
    const artwork = this.getAttribute('artwork');
    navigator.mediaSession.metadata = new MediaMetadata({
      title,
      artist,
      album: this.getAttribute('album') ?? '',
      artwork: artwork ? [{ src: new URL(artwork, document.baseURI).href }] : [],
    });
    setMediaAction('play', () => this.play());
    setMediaAction('pause', () => this.audio.pause());
    setMediaAction('previoustrack', this.index > 0 ? () => this.skip(-1) : null);
    setMediaAction('nexttrack', this.index < this.tracks.length - 1 ? () => this.skip(1) : null);
    setMediaAction('seekto', (details) => this.seekTo(details.seekTime));
  }
}

customElements.define('roqgarage-player', RoqGaragePlayer);
