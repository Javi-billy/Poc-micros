import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { GatewayService } from './core/services/gateway.service';
import { InventoryItem, Order, ChatMessage, AvailabilityResponse } from './core/models/ecosystem.models';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="min-h-screen bg-slate-950 text-slate-100 p-6 font-sans">
      <header class="max-w-7xl mx-auto mb-8 flex justify-between items-center border-b border-slate-800 pb-4">
        <div>
          <h1 class="text-2xl font-bold text-emerald-400">Poc-Micros</h1>
          <p class="text-sm text-slate-400">Gateway: localhost:8089 • Kafka Avro • Hexagonal • ArchUnit • PostgreSQL • Retryable • Zipkin • Resilience4j • Redis • Outbox • Saga • Ollama llama3.2</p>
        </div>
		@if (isAuthenticated()) {
          <div class="flex items-center gap-3">
            <span class="text-xs text-slate-400">
              Conectado como <strong class="text-emerald-400">{{ currentUser() }}</strong>
            </span>
            <button (click)="logout()" class="px-4 py-2 bg-rose-600/20 hover:bg-rose-600/30 text-rose-300 border border-rose-500/40 rounded-lg text-sm font-medium transition">
              Cerrar Sesión
            </button>
          </div>
        }
		
      </header>
      @if (errorMessage()) {
        <div class="max-w-7xl mx-auto mb-6 bg-rose-500/15 border border-rose-500/50 text-rose-200 px-4 py-3 rounded-xl flex justify-between items-center text-sm">
          <div class="flex items-center gap-2">
            <span class="font-bold text-rose-400">Error:</span>
            <span>{{ errorMessage() }}</span>
          </div>
          <button (click)="errorMessage.set(null)" class="text-rose-400 hover:text-rose-200 font-bold px-2">
            ✕
          </button>
        </div>
      }
	  @if (!isAuthenticated()) {
        <div class="max-w-md mx-auto mt-16 bg-slate-900 border border-slate-800 rounded-xl p-6 flex flex-col gap-4">
          <h2 class="text-xl font-bold text-emerald-400">Iniciar Sesión en Poc-Micros</h2>
          <p class="text-xs text-slate-400">Acceso protegido mediante JWT en ms-api-gateway (admin / 1234)</p>
          <input [(ngModel)]="loginUser" placeholder="Usuario" class="bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
          <input [(ngModel)]="loginPass" type="password" (keyup.enter)="doLogin()" placeholder="Contraseña" class="bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
          <button (click)="doLogin()" class="bg-emerald-600 hover:bg-emerald-500 py-2 rounded-lg text-sm font-semibold">
            Entrar al Panel
          </button>
        </div>
      } @else {
      <main class="max-w-7xl mx-auto grid grid-cols-1 lg:grid-cols-3 gap-6">
        <!-- COLUMNA 1: INVENTARIO -->
        <section class="bg-slate-900 border border-slate-800 rounded-xl p-5 flex flex-col gap-4">
          <h2 class="text-lg font-semibold text-sky-400">1. Inventario (/api/inventory)</h2>

          <!-- Gestión de Stock -->
          <div class="flex flex-col gap-2">
            <div class="flex gap-2">
              <input [(ngModel)]="newCode" placeholder="Código (ej. PROD-100)" class="w-2/3 bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
              <input [(ngModel)]="newQty" type="number" placeholder="Cant." class="w-1/3 bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            </div>
            <div class="grid grid-cols-3 gap-1.5">
              <button (click)="increaseStock()" class="bg-sky-600 hover:bg-sky-500 py-1.5 rounded-lg text-xs font-semibold">
                + Sumar
              </button>
              <button (click)="decreaseStock()" class="bg-rose-600 hover:bg-rose-500 py-1.5 rounded-lg text-xs font-semibold">
                - Restar
              </button>
              <button (click)="createNewProduct()" class="bg-emerald-600 hover:bg-emerald-500 py-1.5 rounded-lg text-xs font-semibold">
                Crear Nuevo
              </button>
            </div>
          </div>

          <!-- Comprobar Disponibilidad Puntual -->
          <div class="bg-slate-800/40 p-3 rounded-lg border border-slate-800 flex flex-col gap-2">
            <span class="text-xs text-slate-400 font-medium">Comprobar disponibilidad (GET /&#123;code&#125;)</span>
            <div class="flex gap-2">
              <input [(ngModel)]="checkCode" placeholder="PROD-100" class="w-1/2 bg-slate-800 border border-slate-700 rounded-lg px-2.5 py-1.5 text-xs" />
              <input [(ngModel)]="checkQty" type="number" placeholder="Cant." class="w-1/4 bg-slate-800 border border-slate-700 rounded-lg px-2.5 py-1.5 text-xs" />
              <button (click)="verifyAvailability()" class="w-1/4 bg-slate-700 hover:bg-slate-600 rounded-lg text-xs font-semibold">Validar</button>
            </div>
            @if (availabilityResult()) {
              <div class="text-xs mt-1">
                Producto <span class="font-mono font-bold">{{ availabilityResult()?.productCode }}</span>:
                <span [ngClass]="availabilityResult()?.available ? 'text-emerald-400' : 'text-rose-400'" class="font-bold">
                  {{ availabilityResult()?.available ? 'Disponible' : 'Sin stock suficiente' }}
                </span>
              </div>
            }
          </div>

          <!-- Stock Exacto Consultado (GET /{code}/quantity) -->
          <div class="space-y-2 overflow-y-auto max-h-72">
            <span class="text-xs text-slate-400 font-medium">Stock actual en base de datos</span>
            @for (item of inventory(); track item.productCode) {
              <div class="flex justify-between items-center bg-slate-800/60 p-3 rounded-lg border border-slate-700/50">
                <span class="font-mono font-semibold text-slate-200">{{ item.productCode }}</span>
                <span class="px-2.5 py-1 rounded-full text-xs font-bold bg-sky-500/20 text-sky-300">
                  Stock: {{ item.quantity }}
                </span>
              </div>
            }
          </div>
        </section>

                <!-- COLUMNA 2: PEDIDOS & SAGA -->
        <section class="bg-slate-900 border border-slate-800 rounded-xl p-5 flex flex-col gap-4">
          <div class="flex justify-between items-center">
            <h2 class="text-lg font-semibold text-amber-400">2. Pedidos & Saga (/api/orders)</h2>
            <button (click)="loadOrders()" class="px-2.5 py-1 bg-amber-500/20 hover:bg-amber-500/30 text-amber-300 rounded-lg text-xs font-semibold transition">
              Listar Pedidos ({{ orders().length }})
            </button>
          </div>

          <!-- Formulario Crear Pedido -->
          <div class="grid grid-cols-3 gap-2">
            <input [(ngModel)]="orderCode" placeholder="PROD-100" class="bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            <input [(ngModel)]="orderQty" type="number" placeholder="Cant." class="bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            <input [(ngModel)]="orderAmount" type="number" placeholder="Total €" class="bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            <input [(ngModel)]="orderEmail" placeholder="cliente@email.com" class="col-span-3 bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            <button (click)="placeOrder()" class="col-span-3 bg-amber-600 hover:bg-amber-500 py-2 rounded-lg text-sm font-semibold">
              Lanzar Pedido (Outbox -> Kafka)
            </button>
          </div>

          <!-- Filtro rápido por ID o Estado -->
          <div class="flex gap-2">
            <input [(ngModel)]="orderFilter" placeholder="Filtrar por ID, producto o estado..."
                   class="w-full bg-slate-800/60 border border-slate-700 rounded-lg px-3 py-1.5 text-xs" />
          </div>

          <!-- Listado de Pedidos -->
          <div class="space-y-2 overflow-y-auto max-h-72">
            @for (order of filteredOrders(); track order.orderId) {
              <div class="bg-slate-800/60 p-3 rounded-lg border border-slate-700/50 flex flex-col gap-2">
                <div class="flex justify-between items-center">
                  <span class="font-mono text-xs text-slate-400 truncate w-40" [title]="order.orderId">{{ order.orderId }}</span>
                  <span [ngClass]="{
                    'bg-yellow-500/20 text-yellow-300 animate-pulse': order.status === 'PENDING',
                    'bg-emerald-500/20 text-emerald-300': order.status === 'CONFIRMED',
                    'bg-rose-500/20 text-rose-300': order.status === 'CANCELLED'
                  }" class="px-2 py-0.5 rounded text-xs font-bold">
                    {{ order.status }}
                  </span>
                </div>
                <div class="flex justify-between items-center text-sm">
                  <span>{{ order.productCode }} (x{{ order.quantity }})</span>
                  @if (order.status === 'CONFIRMED') {
                    <button (click)="cancel(order.orderId)" class="text-xs text-rose-400 hover:underline">
                      Anular Pedido
                    </button>
                  }
                </div>
              </div>
            } @empty {
              <p class="text-xs text-slate-500 text-center py-4">No hay pedidos registrados. Pulsa "Listar Pedidos" o lanza uno nuevo.</p>
            }
          </div>
        </section>


        <!-- COLUMNA 3: ASISTENTE IA -->
        <section class="bg-slate-900 border border-slate-800 rounded-xl p-5 flex flex-col justify-between h-[560px]">
          <h2 class="text-lg font-semibold text-purple-400 mb-3">3. Asistente IA (Spring AI)</h2>
          <div class="flex-1 overflow-y-auto space-y-3 pr-1 mb-3">
            @for (msg of messages(); track $index) {
              <div [ngClass]="msg.sender === 'user' ? 'ml-8 bg-purple-600/30 border-purple-500/40' : 'mr-8 bg-slate-800 border-slate-700'"
                   class="p-3 rounded-xl border text-sm whitespace-pre-wrap">
                <p class="text-[10px] uppercase tracking-wider text-slate-400 mb-1">{{ msg.sender }}</p>
                {{ msg.text }}
              </div>
            }
            @if (aiLoading()) {
              <div class="text-xs text-purple-300 animate-pulse">llama3.2 ejecutando herramientas (&#64;Tool)...</div>
            }
          </div>
          <div class="flex gap-2">
            <input [(ngModel)]="chatInput" (keyup.enter)="askAi()" placeholder="Ej: Compra 2 PROD-100..."
                   class="flex-1 bg-slate-800 border border-slate-700 rounded-lg px-3 py-2 text-sm" />
            <button (click)="askAi()" [disabled]="aiLoading()" class="px-4 py-2 bg-purple-600 hover:bg-purple-500 rounded-lg text-sm font-semibold disabled:opacity-50">
              Enviar
            </button>
          </div>
        </section>
      </main>
	  }
    </div>
  `
})
export class AppComponent implements OnInit {
  private gateway = inject(GatewayService);

  inventory = signal<InventoryItem[]>([]);
  availabilityResult = signal<AvailabilityResponse | null>(null);
  orders = signal<Order[]>([]);
  messages = signal<ChatMessage[]>([
    { sender: 'ai', text: 'Hola, soy tu asistente. ¿En qué te ayudo?', timestamp: new Date() }
  ]);
  aiLoading = signal(false);

  newCode = 'PROD-100';
  newQty = 5;
  checkCode = 'PROD-100';
  checkQty = 3;

  orderCode = 'PROD-100';
  orderQty = 3;
  orderAmount = 60;
  orderEmail = 'juan@email.com';
  chatInput = '';

  isAuthenticated = signal<boolean>(!!localStorage.getItem('jwt_token'));
  currentUser = signal<string>(localStorage.getItem('jwt_user') || '');
  loginUser = 'admin';
  loginPass = '1234';

  doLogin() {
    this.errorMessage.set(null);
    this.gateway.login(this.loginUser, this.loginPass).subscribe({
      next: (res) => {
        localStorage.setItem('jwt_token', res.token);
        localStorage.setItem('jwt_user', res.username);
        this.isAuthenticated.set(true);
        this.currentUser.set(res.username);
        this.refreshAll();
      },
      error: () => this.errorMessage.set('Usuario o contraseña incorrectos (prueba admin / 1234).')
    });
  }

  logout() {
    localStorage.removeItem('jwt_token');
    localStorage.removeItem('jwt_user');
    this.isAuthenticated.set(false);
    this.currentUser.set('');
  }


  ngOnInit() {
    this.refreshAll();
  }

  refreshAll() {
    this.loadProductStock(this.newCode);
    this.gateway.watchOrdersSaga().subscribe({
      next: (data) => {
        this.orders.set(data);
        this.loadProductStock(this.newCode);
      },
      error: () => console.warn('Error cargando pedidos')
    });
  }

  loadProductStock(code: string) {
    if (!code.trim()) return;
    this.gateway.getProductQuantity(code).subscribe({
      next: (item) => {
        this.inventory.update((list) => {
          const filtered = list.filter((p) => p.productCode !== item.productCode);
          return [item, ...filtered];
        });
      },
      error: () => console.warn(`Producto ${code} no encontrado en inventario`)
    });
  }

  increaseStock() {
    this.errorMessage.set(null);
    this.gateway.increaseStock(this.newCode, this.newQty).subscribe({
      next: () => this.loadProductStock(this.newCode),
      error: (err) => this.showError(err, `No se pudo incrementar stock a "${this.newCode}" (producto inexistente o stock insuficiente).`)
    });
  }

  decreaseStock() {
    this.errorMessage.set(null);
	this.gateway.decreaseStock(this.newCode, this.newQty).subscribe({
      next: () => this.loadProductStock(this.newCode),
      error: (err) => this.showError(err, `No se pudo restar stock a "${this.newCode}" (producto inexistente o stock insuficiente).`)
    });
  }
  
  createNewProduct() {
    this.errorMessage.set(null);
	this.gateway.createProduct({ productCode: this.newCode, quantity: this.newQty }).subscribe({
      next: () => this.loadProductStock(this.newCode),
      error: (err) => this.showError(err, `Error creando el producto "${this.newCode}".`)
    });
  }

  verifyAvailability() {
    this.errorMessage.set(null);
	this.gateway.checkAvailability(this.checkCode, this.checkQty).subscribe({
      next: (res) => this.availabilityResult.set(res),
      error: () => this.availabilityResult.set({ productCode: this.checkCode, available: false })
    });
  }

  placeOrder() {
    this.errorMessage.set(null);
	this.gateway.createOrder({
      productCode: this.orderCode,
        quantity: this.orderQty,
        totalAmount: this.orderAmount,
        customerEmail: this.orderEmail
    }).subscribe(() => this.refreshAll());
  }

  cancel(id: string) {
    this.gateway.cancelOrder(id).subscribe(() => this.refreshAll());
  }
  
  askAi() {
    if (!this.chatInput.trim()) return;
    const prompt = this.chatInput;
    this.messages.update((m) => [...m, { sender: 'user', text: prompt, timestamp: new Date() }]);
    this.chatInput = '';
    this.aiLoading.set(true);

    this.gateway.sendChatPrompt(prompt).subscribe({
      next: (res) => {
        this.messages.update((m) => [...m, { sender: 'ai', text: res.respuesta, timestamp: new Date() }]);
        this.aiLoading.set(false);
        this.refreshAll();
      },
      error: () => {
        this.messages.update((m) => [...m, { sender: 'ai', text: 'Error conectando con ms-asistente-ia.', timestamp: new Date() }]);
        this.aiLoading.set(false);
      }
    });
  }
  
  orderFilter = '';

  loadOrders() {
    this.errorMessage.set(null);
    this.gateway.getOrders().subscribe({
      next: (data) => this.orders.set(data),      
	  error: (err) => this.showError(err, `Error listando pedidos.`)
    });
  }

  filteredOrders() {
    const term = this.orderFilter.toLowerCase().trim();
    if (!term) return this.orders();
    return this.orders().filter(
      (o) =>
        o.orderId.toLowerCase().includes(term) ||
        o.productCode.toLowerCase().includes(term) ||
        o.status.toLowerCase().includes(term)
    );
  }
  errorMessage = signal<string | null>(null);

  private showError(err: any, fallbackMessage: string) {
    const backendMsg =
      typeof err?.error === 'string'
        ? err.error
        : err?.error?.message || err?.error?.detail || err?.error?.error;

    this.errorMessage.set(backendMsg ? `${fallbackMessage} (${backendMsg})` : fallbackMessage);

    // Ocultar automáticamente tras 6 segundos
    setTimeout(() => this.errorMessage.set(null), 6000);
  }


}
